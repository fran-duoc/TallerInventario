package com.taller.inventario

import com.taller.inventario.data.local.SesionLocalDao
import com.taller.inventario.data.local.SesionLocalEntity
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.remote.api.AdminApiService
import com.taller.inventario.data.remote.api.AuthApiService
import com.taller.inventario.data.remote.dto.*
import com.taller.inventario.data.repository.AuthRepository
import com.taller.inventario.ui.auth.AuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelAndRepoTest {

    private val testDispatcher = StandardTestDispatcher()
    private val sesionDao: SesionLocalDao = mockk(relaxed = true)
    private val authApi: AuthApiService = mockk(relaxed = true)
    private val adminApi: AdminApiService = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun authRepository_loginOnlineYFallbackOffline() = runTest {
        coEvery { sesionDao.getSesion() } returns null
        val repo = AuthRepository(sesionDao, authApi, adminApi, testDispatcher)

        val userDto = UsuarioDto(1L, "admin@taller.cl", "Admin", "+569", "ADMINISTRADOR", setOf("ADMIN_USUARIOS"), true)
        coEvery { authApi.login(any()) } returns Response.success(AuthResponseDto("tok-123", userDto))

        val resOnline = repo.login("admin@taller.cl", "Admin123!")
        assertTrue(resOnline.isSuccess)
        assertEquals(RolUsuario.ADMINISTRADOR, resOnline.getOrNull()?.rol)
        coVerify { sesionDao.saveSesion(any()) }

        // Fallback offline cuando no hay red
        coEvery { authApi.login(any()) } throws IOException("No network")
        val resOffline = repo.login("bodega@taller.cl", "Bodega123!")
        assertTrue(resOffline.isSuccess)
        assertTrue(resOffline.getOrNull()?.isOfflineSession == true)
        assertEquals(RolUsuario.ENCARGADO_DE_BODEGA, resOffline.getOrNull()?.rol)

        val resOfflineBad = repo.login("bodega@taller.cl", "wrong")
        assertTrue(resOfflineBad.isFailure)

        repo.logout()
        coVerify { sesionDao.clearSesion() }
    }

    @Test
    fun authViewModel_validacionesYFlujosCompletos() = runTest {
        coEvery { sesionDao.getSesion() } returns SesionLocalEntity(
            1, "tok", 1L, "admin@taller.cl", "Admin", "123", "ADMINISTRADOR", "ADMIN_USUARIOS,PERFIL_EDITAR", true
        )
        val repo = AuthRepository(sesionDao, authApi, adminApi, testDispatcher)
        val vm = AuthViewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.initialized)
        assertEquals(RolUsuario.ADMINISTRADOR, vm.uiState.value.session?.rol)

        // Validaciones login
        vm.onLoginCorreoChange("correo-malo")
        vm.onLoginPasswordChange("")
        vm.iniciarSesion()
        assertNotNull(vm.uiState.value.loginCorreoError)
        assertNotNull(vm.uiState.value.loginPasswordError)

        // Validaciones registro
        vm.onRegNombreChange("A")
        vm.onRegCorreoChange("bad")
        vm.onRegPasswordChange("123")
        vm.onRegConfirmChange("456")
        vm.registrarCuenta()
        assertNotNull(vm.uiState.value.regNombreError)
        assertNotNull(vm.uiState.value.regCorreoError)
        assertNotNull(vm.uiState.value.regPasswordError)
        assertNotNull(vm.uiState.value.regConfirmError)

        // Registro exitoso
        val cliDto = UsuarioDto(4L, "nuevo@taller.cl", "Cliente Nuevo", "", "CLIENTE", emptySet(), true)
        coEvery { authApi.registrar(any()) } returns Response.success(AuthResponseDto("tok-cli", cliDto))
        vm.onRegNombreChange("Cliente Nuevo")
        vm.onRegCorreoChange("nuevo@taller.cl")
        vm.onRegTelefonoChange("+56912345678")
        vm.onRegPasswordChange("Clave123")
        vm.onRegConfirmChange("Clave123")
        vm.registrarCuenta()
        advanceUntilIdle()
        assertEquals("Cliente Nuevo", vm.uiState.value.session?.nombre)

        // Recuperar password
        coEvery { authApi.recuperarPassword(any()) } returns Response.success(MessageResponseDto("OK"))
        var recOk = false
        vm.onRecCorreoChange("nuevo@taller.cl")
        vm.onRecPasswordChange("Clave999")
        vm.onRecConfirmChange("Clave999")
        vm.recuperarPassword { recOk = true }
        advanceUntilIdle()
        assertTrue(recOk)

        // Perfil y cambio de clave
        coEvery { authApi.actualizarPerfil(any()) } returns Response.success(cliDto.copy(nombre = "Editado"))
        vm.onPerfilNombreChange("Editado")
        vm.onPerfilCorreoChange("nuevo@taller.cl")
        vm.onPerfilTelefonoChange("999")
        vm.actualizarPerfil()
        advanceUntilIdle()
        assertEquals("Editado", vm.uiState.value.session?.nombre)

        coEvery { authApi.cambiarPassword(any()) } returns Response.success(MessageResponseDto("Actualizada"))
        vm.onPassActualChange("Clave999")
        vm.onPassNuevaChange("Clave777")
        vm.onPassConfirmChange("Clave777")
        vm.cambiarPassword()
        advanceUntilIdle()
        assertEquals("Actualizada", vm.uiState.value.successMessage)

        // Login via ViewModel
        val adminDto = UsuarioDto(1L, "admin@taller.cl", "Admin", "+56", "ADMINISTRADOR", setOf("ADMIN_USUARIOS", "ADMIN_CONFIG"), true)
        coEvery { authApi.login(any()) } returns Response.success(AuthResponseDto("tok-adm", adminDto))
        vm.onLoginCorreoChange("admin@taller.cl")
        vm.onLoginPasswordChange("Admin123!")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertEquals(RolUsuario.ADMINISTRADOR, vm.uiState.value.session?.rol)

        // Flujos Admin
        coEvery { adminApi.listarUsuarios() } returns Response.success(listOf(adminDto))
        coEvery { adminApi.getCatalogoRolesPermisos() } returns Response.success(
            CatalogoRolesPermisosDto(listOf("ADMINISTRADOR", "CLIENTE"), listOf("ADMIN_USUARIOS", "PRODUCTOS_VER"))
        )
        coEvery { adminApi.listarConfiguraciones() } returns Response.success(
            listOf(ConfiguracionSistemaDto("NOMBRE_TALLER", "Taller PA", "Nombre"))
        )
        vm.cargarDatosAdmin()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.adminUsuarios.size)
        assertEquals(1, vm.uiState.value.adminConfiguraciones.size)

        coEvery { adminApi.crearUsuario(any()) } returns Response.success(adminDto.copy(id = 9L, correo = "b@t.cl"))
        vm.crearUsuarioAdmin("b@t.cl", "Bodega", "123", "Bodega123!", "ENCARGADO_DE_BODEGA")
        advanceUntilIdle()

        coEvery { adminApi.actualizarRolYPermisos(any(), any()) } returns Response.success(adminDto)
        vm.actualizarRolYPermisos(1L, "ADMINISTRADOR", setOf("ADMIN_USUARIOS"))
        advanceUntilIdle()

        coEvery { adminApi.actualizarEstadoUsuario(any(), any()) } returns Response.success(adminDto.copy(activo = false))
        vm.cambiarEstadoUsuario(1L, false)
        advanceUntilIdle()

        coEvery { adminApi.actualizarConfiguracion(any(), any()) } returns Response.success(
            ConfiguracionSistemaDto("NOMBRE_TALLER", "Nuevo Nombre", "Desc")
        )
        vm.actualizarConfiguracion("NOMBRE_TALLER", "Nuevo Nombre", "Desc")
        advanceUntilIdle()

        // Actualizar perfil offline
        coEvery { authApi.actualizarPerfil(any()) } throws IOException("Offline")
        vm.actualizarPerfil()
        advanceUntilIdle()

        vm.cerrarSesion()
        advanceUntilIdle()
        assertNull(vm.uiState.value.session)

        vm.limpiarMensajes()
        assertNull(vm.uiState.value.successMessage)
    }
}
