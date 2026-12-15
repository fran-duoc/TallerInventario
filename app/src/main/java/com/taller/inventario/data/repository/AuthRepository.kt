package com.taller.inventario.data.repository

import com.taller.inventario.data.local.SesionLocalDao
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.data.model.parseBackendError
import com.taller.inventario.data.remote.api.AdminApiService
import com.taller.inventario.data.remote.api.AuthApiService
import com.taller.inventario.data.remote.api.RetrofitClient
import com.taller.inventario.data.remote.dto.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

class AuthRepository(
    private val sesionLocalDao: SesionLocalDao,
    private val authApiService: AuthApiService = RetrofitClient.authApiService,
    private val adminApiService: AdminApiService = RetrofitClient.adminApiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    private val _session = MutableStateFlow<UsuarioSession?>(null)
    val session: StateFlow<UsuarioSession?> = _session.asStateFlow()

    // Cuentas locales offline verificadas mediante hash SHA-256 (nunca texto plano)
    private data class OfflineAccount(
        val id: Long,
        val nombre: String,
        val telefono: String,
        val rol: RolUsuario,
        val sha256Hash: String
    )

    private val offlineDemoAccounts = mapOf(
        "admin@taller.cl" to OfflineAccount(1L, "Administrador Taller", "+56911111111", RolUsuario.ADMINISTRADOR, sha256("Admin123!")),
        "bodega@taller.cl" to OfflineAccount(2L, "Encargado de Bodega", "+56922222222", RolUsuario.ENCARGADO_DE_BODEGA, sha256("Bodega123!")),
        "vendedor@taller.cl" to OfflineAccount(3L, "Vendedor Mostrador", "+56933333333", RolUsuario.VENDEDOR, sha256("Vendedor123!")),
        "cliente@taller.cl" to OfflineAccount(4L, "Cliente Taller", "+56944444444", RolUsuario.CLIENTE, sha256("Cliente123!"))
    )

    suspend fun restaurarSesion(): UsuarioSession? = withContext(ioDispatcher) {
        val local = sesionLocalDao.getSesion() ?: return@withContext null
        val restored = UsuarioSession.fromLocal(local)
        RetrofitClient.authToken = restored.token
        _session.value = restored
        restored
    }

    suspend fun login(correo: String, password: String): Result<UsuarioSession> = withContext(ioDispatcher) {
        val emailNorm = correo.trim().lowercase()
        try {
            val response = authApiService.login(LoginRequestDto(emailNorm, password))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val session = UsuarioSession.fromDto(body.token, body.usuario)
                RetrofitClient.authToken = session.token
                sesionLocalDao.saveSesion(session.toLocalEntity())
                _session.value = session
                Result.success(session)
            } else {
                Result.failure(Exception(parseBackendError(response, "Credenciales inválidas")))
            }
        } catch (_: IOException) {
            val offline = offlineDemoAccounts[emailNorm]
            if (offline != null && offline.sha256Hash == sha256(password)) {
                val session = UsuarioSession(
                    token = "OFFLINE-${offline.rol.name}",
                    usuarioId = offline.id,
                    correo = emailNorm,
                    nombre = offline.nombre,
                    telefono = offline.telefono,
                    rol = offline.rol,
                    permisos = Permisos.defaultsForRol(offline.rol),
                    isOfflineSession = true
                )
                RetrofitClient.authToken = null
                sesionLocalDao.saveSesion(session.toLocalEntity())
                _session.value = session
                Result.success(session)
            } else {
                Result.failure(Exception("Sin conexión con el servidor. Verifica tus credenciales o conectividad."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registrar(correo: String, nombre: String, telefono: String, password: String): Result<UsuarioSession> =
        withContext(ioDispatcher) {
            try {
                val response = authApiService.registrar(
                    RegistroRequestDto(correo.trim().lowercase(), nombre.trim(), telefono.trim(), password)
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val session = UsuarioSession.fromDto(body.token, body.usuario)
                    RetrofitClient.authToken = session.token
                    sesionLocalDao.saveSesion(session.toLocalEntity())
                    _session.value = session
                    Result.success(session)
                } else {
                    Result.failure(Exception(parseBackendError(response, "No se pudo completar el registro")))
                }
            } catch (_: IOException) {
                Result.failure(Exception("Se requiere conexión con el servidor para registrar nuevas cuentas"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun recuperarPassword(correo: String, nuevaPassword: String): Result<String> =
        withContext(ioDispatcher) {
            try {
                val response = authApiService.recuperarPassword(
                    RecuperarPasswordRequestDto(correo.trim().lowercase(), nuevaPassword)
                )
                if (response.isSuccessful) {
                    Result.success(response.body()?.message ?: "Contraseña restablecida correctamente")
                } else {
                    Result.failure(Exception(parseBackendError(response, "No se pudo restablecer la contraseña")))
                }
            } catch (_: IOException) {
                Result.failure(Exception("Sin conexión al servidor para recuperar contraseña"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun actualizarPerfil(nombre: String, telefono: String, correo: String): Result<UsuarioSession> =
        withContext(ioDispatcher) {
            val actual = _session.value ?: return@withContext Result.failure(Exception("Sesión no iniciada"))
            try {
                val response = authApiService.actualizarPerfil(
                    ActualizarPerfilRequestDto(nombre.trim(), telefono.trim(), correo.trim().lowercase())
                )
                if (response.isSuccessful && response.body() != null) {
                    val updated = UsuarioSession.fromDto(actual.token, response.body()!!)
                    sesionLocalDao.saveSesion(updated.toLocalEntity())
                    _session.value = updated
                    Result.success(updated)
                } else {
                    Result.failure(Exception(parseBackendError(response, "No se pudo actualizar el perfil")))
                }
            } catch (_: IOException) {
                val updated = actual.copy(nombre = nombre.trim(), telefono = telefono.trim(), correo = correo.trim().lowercase())
                sesionLocalDao.saveSesion(updated.toLocalEntity())
                _session.value = updated
                Result.success(updated)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun cambiarPassword(passwordActual: String, nuevaPassword: String): Result<String> =
        withContext(ioDispatcher) {
            try {
                val response = authApiService.cambiarPassword(
                    CambiarPasswordRequestDto(passwordActual, nuevaPassword)
                )
                if (response.isSuccessful) {
                    Result.success(response.body()?.message ?: "Contraseña actualizada")
                } else {
                    Result.failure(Exception(parseBackendError(response, "No se pudo cambiar la contraseña")))
                }
            } catch (_: IOException) {
                Result.failure(Exception("Se requiere conexión con el servidor para cambiar la contraseña"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun logout() = withContext(ioDispatcher) {
        try {
            if (_session.value?.isOfflineSession == false) {
                authApiService.logout()
            }
        } catch (_: Exception) {
        } finally {
            RetrofitClient.authToken = null
            sesionLocalDao.clearSesion()
            _session.value = null
        }
    }

    // --- Administración ---

    suspend fun listarUsuarios(): Result<List<UsuarioDto>> = withContext(ioDispatcher) {
        try {
            val res = adminApiService.listarUsuarios()
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseBackendError(res, "Error al listar usuarios")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun crearUsuarioAdmin(request: CrearUsuarioAdminRequestDto): Result<UsuarioDto> = withContext(ioDispatcher) {
        try {
            val res = adminApiService.crearUsuario(request)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseBackendError(res, "Error al crear usuario")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarRolPermisos(id: Long, rol: String, permisos: Set<String>): Result<UsuarioDto> =
        withContext(ioDispatcher) {
            try {
                val res = adminApiService.actualizarRolYPermisos(id, ActualizarRolPermisosRequestDto(rol, permisos))
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseBackendError(res, "Error al actualizar rol y permisos")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun actualizarEstadoUsuario(id: Long, activo: Boolean): Result<UsuarioDto> = withContext(ioDispatcher) {
        try {
            val res = adminApiService.actualizarEstadoUsuario(id, ActualizarEstadoUsuarioRequestDto(activo))
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseBackendError(res, "Error al cambiar estado")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCatalogoRolesPermisos(): Result<CatalogoRolesPermisosDto> = withContext(ioDispatcher) {
        try {
            val res = adminApiService.getCatalogoRolesPermisos()
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseBackendError(res, "Error al cargar catálogo")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listarConfiguraciones(): Result<List<ConfiguracionSistemaDto>> = withContext(ioDispatcher) {
        try {
            val res = adminApiService.listarConfiguraciones()
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseBackendError(res, "Error al cargar configuraciones")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarConfiguracion(clave: String, valor: String, descripcion: String?): Result<ConfiguracionSistemaDto> =
        withContext(ioDispatcher) {
            try {
                val res = adminApiService.actualizarConfiguracion(clave, ActualizarConfiguracionRequestDto(valor, descripcion))
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseBackendError(res, "Error al guardar configuración")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
