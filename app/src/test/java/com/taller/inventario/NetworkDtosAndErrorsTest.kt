package com.taller.inventario

import com.taller.inventario.data.local.*
import com.taller.inventario.data.model.parseBackendError
import com.taller.inventario.data.remote.api.AdminApiService
import com.taller.inventario.data.remote.api.AuthApiService
import com.taller.inventario.data.remote.api.CatalogosApiService
import com.taller.inventario.data.remote.api.OperacionesApiService
import com.taller.inventario.data.remote.api.ProductoApiService
import com.taller.inventario.data.remote.dto.*
import com.taller.inventario.data.repository.AuthRepository
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkDtosAndErrorsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun parseBackendError_extraeMensajeJsonOHttp() {
        val jsonBody = """{"status":400,"error":"Regla","message":"Stock insuficiente"}"""
            .toResponseBody("application/json".toMediaType())
        val errResp = Response.error<String>(400, jsonBody)
        assertEquals("Stock insuficiente", parseBackendError(errResp))

        val plainResp = Response.error<String>(500, "raw".toResponseBody())
        assertTrue(parseBackendError(plainResp, "Fallo").contains("500"))
    }

    @Test
    fun networkDtos_instancianYValidanCampos() {
        val dash = DashboardResumenDto(
            totalProductos = 5,
            stockTotalUnidades = 30,
            productosBajoStock = 1,
            productosAgotados = 1,
            ultimasVentas = emptyList(),
            ultimosIngresos = emptyList(),
            movimientosRecientes = listOf(
                MovimientoInventarioDto(1L, "OP", "2026-12-15", "SALIDA_POR_VENTA", "P1", "Prod", 2, 10, 8, "Admin", "BOL-1", "Obs")
            )
        )
        assertEquals(5, dash.totalProductos)
        assertEquals(1, dash.movimientosRecientes.size)
        assertEquals("SALIDA_POR_VENTA", dash.movimientosRecientes[0].tipo)

        val errBody = """{"message":"Acceso denegado"}""".toResponseBody("application/json".toMediaType())
        assertNotNull(errBody)
    }

    @Test
    fun operacionesRepository_erroresHttpYRefrescoOnline() = runTest {
        val productoDao: ProductoDao = mockk(relaxed = true)
        val proveedorDao: ProveedorDao = mockk(relaxed = true)
        val ventaDao: VentaDao = mockk(relaxed = true)
        val ingresoDao: IngresoDao = mockk(relaxed = true)
        val consumoDao: ConsumoInternoDao = mockk(relaxed = true)
        val devolucionDao: DevolucionDao = mockk(relaxed = true)
        val movimientoDao: MovimientoDao = mockk(relaxed = true)
        val pendienteDao: OperacionPendienteDao = mockk(relaxed = true)
        val opApi: OperacionesApiService = mockk(relaxed = true)
        val prodApi: ProductoApiService = mockk(relaxed = true)
        val catApi: CatalogosApiService = mockk(relaxed = true)

        coEvery { productoDao.getAllProductos() } returns flowOf(emptyList())
        val repo = OperacionesRepository(
            productoDao, proveedorDao, ventaDao, ingresoDao, consumoDao,
            devolucionDao, movimientoDao, pendienteDao, opApi, prodApi, catApi, testDispatcher
        )

        val err400 = """{"message":"Stock insuficiente en servidor"}""".toResponseBody("application/json".toMediaType())
        coEvery { opApi.registrarVenta(any()) } returns Response.error(400, err400)
        val resV = repo.registrarVenta(null, null, true, null, listOf(ItemVentaRequestDto("P1", 1)), "v@t.cl", "Vend")
        assertTrue(resV.isFailure)
        assertEquals("Stock insuficiente en servidor", resV.exceptionOrNull()?.message)

        coEvery { opApi.registrarIngreso(any()) } returns Response.error(400, err400)
        val resI = repo.registrarIngreso("P1", "Prov", null, null, listOf(ItemIngresoRequestDto("P1", 1, 100.0)), "Bod")
        assertTrue(resI.isFailure)

        coEvery { opApi.registrarConsumo(any()) } returns Response.error(400, err400)
        val resC = repo.registrarConsumo("P1", 1, "Mot", null, "Bod")
        assertTrue(resC.isFailure)

        coEvery { opApi.registrarDevolucion(any()) } returns Response.error(400, err400)
        val ventaLocal = VentaEntity(1L, 1L, "OP", "BOL-1", null, "Cli", true, "v@t.cl", "Vend", "now", 100.0, "COMPLETADA", "", "[]")
        val resD = repo.registrarDevolucion(ventaLocal, "P1", 1, "Mot", "BUEN_ESTADO", "Bod")
        assertTrue(resD.isFailure)

        coEvery { prodApi.getProductos(any(), any()) } returns Response.success(
            listOf(ProductoNetworkDto("P1", "Prod", "Marca", "Cat", "Un", 5, 2, 100.0, 200.0, "ZA", "E1", "N1", "Prov", "DISPONIBLE"))
        )
        coEvery { opApi.listarMovimientos(any(), any()) } returns Response.success(
            listOf(MovimientoInventarioDto(1L, "OP", "now", "INGRESO_POR_COMPRA", "P1", "Prod", 5, 0, 5, "Admin", "OC-1", "Obs"))
        )
        coEvery { opApi.listarVentas() } returns Response.success(
            listOf(VentaDto(1L, "OP", "BOL-1", null, "Mostrador", true, "v@t.cl", "Vend", "now", 200.0, "COMPLETADA"))
        )
        coEvery { opApi.listarIngresos() } returns Response.success(
            listOf(IngresoDto(1L, "OP", "OC-1", "P1", "Prov", "now", "Bod", 100.0))
        )
        coEvery { opApi.listarConsumos() } returns Response.success(
            listOf(ConsumoInternoDto(1L, "OP", "P1", "Prod", 1, "Taller", "now", "Bod"))
        )
        coEvery { opApi.listarDevoluciones() } returns Response.success(
            listOf(DevolucionDto(1L, "OP", 1L, "BOL-1", "P1", "Prod", 1, "Mot", "BUEN_ESTADO", true, "now", "Bod"))
        )

        repo.refrescarTodoDesdeBackend()
    }

    @Test
    fun authYCatalogosRepositories_erroresHttpYMetodosAdmin() = runTest {
        val sesionDao: SesionLocalDao = mockk(relaxed = true)
        val authApi: AuthApiService = mockk(relaxed = true)
        val adminApi: AdminApiService = mockk(relaxed = true)
        val err = """{"message":"Error controlado"}""".toResponseBody("application/json".toMediaType())

        val authRepo = AuthRepository(sesionDao, authApi, adminApi, testDispatcher)
        coEvery { authApi.login(any()) } returns Response.error(401, err)
        assertTrue(authRepo.login("a@a.cl", "123").isFailure)

        coEvery { authApi.registrar(any()) } returns Response.error(400, err)
        assertTrue(authRepo.registrar("a@a.cl", "Nom", "", "123456").isFailure)

        coEvery { authApi.recuperarPassword(any()) } returns Response.error(400, err)
        assertTrue(authRepo.recuperarPassword("a@a.cl", "123456").isFailure)

        coEvery { authApi.cambiarPassword(any()) } returns Response.error(400, err)
        assertTrue(authRepo.cambiarPassword("a", "b").isFailure)

        coEvery { adminApi.listarUsuarios() } returns Response.error(403, err)
        assertTrue(authRepo.listarUsuarios().isFailure)
        coEvery { adminApi.crearUsuario(any()) } returns Response.error(400, err)
        assertTrue(authRepo.crearUsuarioAdmin(CrearUsuarioAdminRequestDto("a@a.cl", "N", "", "123456", "CLIENTE")).isFailure)
        coEvery { adminApi.actualizarRolYPermisos(any(), any()) } returns Response.error(403, err)
        assertTrue(authRepo.actualizarRolPermisos(1L, "CLIENTE", emptySet()).isFailure)
        coEvery { adminApi.actualizarEstadoUsuario(any(), any()) } returns Response.error(403, err)
        assertTrue(authRepo.actualizarEstadoUsuario(1L, false).isFailure)
        coEvery { adminApi.getCatalogoRolesPermisos() } returns Response.error(403, err)
        assertTrue(authRepo.getCatalogoRolesPermisos().isFailure)
        coEvery { adminApi.listarConfiguraciones() } returns Response.error(403, err)
        assertTrue(authRepo.listarConfiguraciones().isFailure)
        coEvery { adminApi.actualizarConfiguracion(any(), any()) } returns Response.error(403, err)
        assertTrue(authRepo.actualizarConfiguracion("K", "V", null).isFailure)

        val catApi: CatalogosApiService = mockk(relaxed = true)
        val catRepo = CatalogosRepository(mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), catApi, testDispatcher)
        coEvery { catApi.listarProveedores(any()) } returns Response.error(403, err)
        assertTrue(catRepo.refrescarProveedores().isFailure)
        coEvery { catApi.listarClientes(any()) } returns Response.error(403, err)
        assertTrue(catRepo.refrescarClientes().isFailure)
        coEvery { catApi.listarUbicaciones() } returns Response.error(403, err)
        assertTrue(catRepo.refrescarUbicaciones().isFailure)
        coEvery { catApi.crearProveedor(any()) } returns Response.error(400, err)
        assertTrue(catRepo.guardarProveedor(ProveedorEntity("P1", "P", "p@p.cl"), false).isFailure)
        coEvery { catApi.crearCliente(any()) } returns Response.error(400, err)
        assertTrue(catRepo.guardarCliente(ClienteEntity(nombre = "Cli")).isFailure)
    }
}
