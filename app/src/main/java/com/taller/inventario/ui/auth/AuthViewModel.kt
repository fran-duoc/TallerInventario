package com.taller.inventario.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.data.remote.dto.ConfiguracionSistemaDto
import com.taller.inventario.data.remote.dto.CrearUsuarioAdminRequestDto
import com.taller.inventario.data.remote.dto.UsuarioDto
import com.taller.inventario.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val session: UsuarioSession? = null,
    val initialized: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,

    // Login
    val loginCorreo: String = "",
    val loginPassword: String = "",
    val loginCorreoError: String? = null,
    val loginPasswordError: String? = null,

    // Registro
    val regNombre: String = "",
    val regCorreo: String = "",
    val regTelefono: String = "",
    val regPassword: String = "",
    val regConfirmPassword: String = "",
    val regNombreError: String? = null,
    val regCorreoError: String? = null,
    val regPasswordError: String? = null,
    val regConfirmError: String? = null,

    // Recuperar contraseña
    val recCorreo: String = "",
    val recNuevaPassword: String = "",
    val recConfirmPassword: String = "",
    val recCorreoError: String? = null,
    val recPasswordError: String? = null,
    val recConfirmError: String? = null,

    // Perfil
    val perfilNombre: String = "",
    val perfilCorreo: String = "",
    val perfilTelefono: String = "",
    val perfilNombreError: String? = null,
    val perfilCorreoError: String? = null,
    val passActual: String = "",
    val passNueva: String = "",
    val passConfirm: String = "",
    val passActualError: String? = null,
    val passNuevaError: String? = null,
    val passConfirmError: String? = null,

    // Admin
    val adminUsuarios: List<UsuarioDto> = emptyList(),
    val adminRoles: List<String> = RolUsuario.entries.map { it.name },
    val adminPermisosCatalogo: List<String> = emptyList(),
    val adminConfiguraciones: List<ConfiguracionSistemaDto> = emptyList(),
    val adminLoading: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.session.collect { sess ->
                _uiState.update { state ->
                    state.copy(
                        session = sess,
                        perfilNombre = sess?.nombre ?: state.perfilNombre,
                        perfilCorreo = sess?.correo ?: state.perfilCorreo,
                        perfilTelefono = sess?.telefono ?: state.perfilTelefono
                    )
                }
            }
        }
        viewModelScope.launch {
            authRepository.restaurarSesion()
            _uiState.update { it.copy(initialized = true) }
        }
    }

    fun onLoginCorreoChange(v: String) = _uiState.update { it.copy(loginCorreo = v, loginCorreoError = null, errorMessage = null) }
    fun onLoginPasswordChange(v: String) = _uiState.update { it.copy(loginPassword = v, loginPasswordError = null, errorMessage = null) }

    fun onRegNombreChange(v: String) = _uiState.update { it.copy(regNombre = v, regNombreError = null, errorMessage = null) }
    fun onRegCorreoChange(v: String) = _uiState.update { it.copy(regCorreo = v, regCorreoError = null, errorMessage = null) }
    fun onRegTelefonoChange(v: String) = _uiState.update { it.copy(regTelefono = v, errorMessage = null) }
    fun onRegPasswordChange(v: String) = _uiState.update { it.copy(regPassword = v, regPasswordError = null, errorMessage = null) }
    fun onRegConfirmChange(v: String) = _uiState.update { it.copy(regConfirmPassword = v, regConfirmError = null, errorMessage = null) }

    fun onRecCorreoChange(v: String) = _uiState.update { it.copy(recCorreo = v, recCorreoError = null, errorMessage = null) }
    fun onRecPasswordChange(v: String) = _uiState.update { it.copy(recNuevaPassword = v, recPasswordError = null, errorMessage = null) }
    fun onRecConfirmChange(v: String) = _uiState.update { it.copy(recConfirmPassword = v, recConfirmError = null, errorMessage = null) }

    fun onPerfilNombreChange(v: String) = _uiState.update { it.copy(perfilNombre = v, perfilNombreError = null) }
    fun onPerfilCorreoChange(v: String) = _uiState.update { it.copy(perfilCorreo = v, perfilCorreoError = null) }
    fun onPerfilTelefonoChange(v: String) = _uiState.update { it.copy(perfilTelefono = v) }

    fun onPassActualChange(v: String) = _uiState.update { it.copy(passActual = v, passActualError = null) }
    fun onPassNuevaChange(v: String) = _uiState.update { it.copy(passNueva = v, passNuevaError = null) }
    fun onPassConfirmChange(v: String) = _uiState.update { it.copy(passConfirm = v, passConfirmError = null) }

    fun limpiarMensajes() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }

    fun iniciarSesion() {
        val s = _uiState.value
        val correoErr = validarCorreo(s.loginCorreo)
        val passErr = if (s.loginPassword.isBlank()) "Ingresa tu contraseña" else null
        if (correoErr != null || passErr != null) {
            _uiState.update { it.copy(loginCorreoError = correoErr, loginPasswordError = passErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = authRepository.login(s.loginCorreo, s.loginPassword)
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(isLoading = false, loginPassword = "", successMessage = "Bienvenido, ${res.getOrNull()?.nombre}")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message ?: "Error al iniciar sesión")
                }
            }
        }
    }

    fun registrarCuenta(onSuccess: () -> Unit = {}) {
        val s = _uiState.value
        val nomErr = if (s.regNombre.trim().length < 2) "El nombre es obligatorio" else null
        val corErr = validarCorreo(s.regCorreo)
        val passErr = validarPasswordSegura(s.regPassword)
        val confErr = if (s.regConfirmPassword != s.regPassword) "Las contraseñas no coinciden" else null

        if (nomErr != null || corErr != null || passErr != null || confErr != null) {
            _uiState.update {
                it.copy(regNombreError = nomErr, regCorreoError = corErr, regPasswordError = passErr, regConfirmError = confErr)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = authRepository.registrar(s.regCorreo, s.regNombre, s.regTelefono, s.regPassword)
            if (res.isSuccess) {
                _uiState.update { it.copy(isLoading = false, regPassword = "", regConfirmPassword = "", successMessage = "Cuenta registrada con éxito") }
                onSuccess()
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun recuperarPassword(onSuccess: () -> Unit) {
        val s = _uiState.value
        val corErr = validarCorreo(s.recCorreo)
        val passErr = validarPasswordSegura(s.recNuevaPassword)
        val confErr = if (s.recConfirmPassword != s.recNuevaPassword) "Las contraseñas no coinciden" else null
        if (corErr != null || passErr != null || confErr != null) {
            _uiState.update { it.copy(recCorreoError = corErr, recPasswordError = passErr, recConfirmError = confErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = authRepository.recuperarPassword(s.recCorreo, s.recNuevaPassword)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        recNuevaPassword = "",
                        recConfirmPassword = "",
                        successMessage = res.getOrNull()
                    )
                }
                onSuccess()
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun actualizarPerfil() {
        val s = _uiState.value
        val nomErr = if (s.perfilNombre.isBlank()) "El nombre es obligatorio" else null
        val corErr = validarCorreo(s.perfilCorreo)
        if (nomErr != null || corErr != null) {
            _uiState.update { it.copy(perfilNombreError = nomErr, perfilCorreoError = corErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = authRepository.actualizarPerfil(s.perfilNombre, s.perfilTelefono, s.perfilCorreo)
            _uiState.update {
                if (res.isSuccess) it.copy(isLoading = false, successMessage = "Perfil actualizado")
                else it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
            }
        }
    }

    fun cambiarPassword() {
        val s = _uiState.value
        val actErr = if (s.passActual.isBlank()) "Ingresa tu contraseña actual" else null
        val nueErr = validarPasswordSegura(s.passNueva)
        val conErr = if (s.passConfirm != s.passNueva) "Las contraseñas no coinciden" else null
        if (actErr != null || nueErr != null || conErr != null) {
            _uiState.update { it.copy(passActualError = actErr, passNuevaError = nueErr, passConfirmError = conErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = authRepository.cambiarPassword(s.passActual, s.passNueva)
            _uiState.update {
                if (res.isSuccess) it.copy(isLoading = false, passActual = "", passNueva = "", passConfirm = "", successMessage = res.getOrNull())
                else it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { AuthUiState(initialized = true) }
        }
    }

    // --- Administración ---

    fun cargarDatosAdmin() {
        val sess = _uiState.value.session ?: return
        if (!sess.tienePermiso(Permisos.ADMIN_USUARIOS)) return
        viewModelScope.launch {
            _uiState.update { it.copy(adminLoading = true) }
            val usersRes = authRepository.listarUsuarios()
            val catRes = authRepository.getCatalogoRolesPermisos()
            val cfgRes = authRepository.listarConfiguraciones()
            _uiState.update {
                it.copy(
                    adminLoading = false,
                    adminUsuarios = usersRes.getOrDefault(it.adminUsuarios),
                    adminRoles = catRes.getOrNull()?.roles ?: it.adminRoles,
                    adminPermisosCatalogo = catRes.getOrNull()?.permisosDisponibles ?: it.adminPermisosCatalogo,
                    adminConfiguraciones = cfgRes.getOrDefault(it.adminConfiguraciones),
                    errorMessage = usersRes.exceptionOrNull()?.message
                )
            }
        }
    }

    fun crearUsuarioAdmin(correo: String, nombre: String, telefono: String, password: String, rol: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminLoading = true) }
            val res = authRepository.crearUsuarioAdmin(
                CrearUsuarioAdminRequestDto(correo.trim(), nombre.trim(), telefono.trim(), password, rol)
            )
            if (res.isSuccess) {
                _uiState.update { it.copy(successMessage = "Usuario creado correctamente") }
                cargarDatosAdmin()
            } else {
                _uiState.update { it.copy(adminLoading = false, errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun actualizarRolYPermisos(usuarioId: Long, rol: String, permisos: Set<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminLoading = true) }
            val res = authRepository.actualizarRolPermisos(usuarioId, rol, permisos)
            if (res.isSuccess) {
                _uiState.update { it.copy(successMessage = "Rol y permisos actualizados") }
                cargarDatosAdmin()
            } else {
                _uiState.update { it.copy(adminLoading = false, errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun cambiarEstadoUsuario(usuarioId: Long, activo: Boolean) {
        viewModelScope.launch {
            val res = authRepository.actualizarEstadoUsuario(usuarioId, activo)
            if (res.isSuccess) cargarDatosAdmin()
            else _uiState.update { it.copy(errorMessage = res.exceptionOrNull()?.message) }
        }
    }

    fun actualizarConfiguracion(clave: String, valor: String, descripcion: String?) {
        viewModelScope.launch {
            val res = authRepository.actualizarConfiguracion(clave, valor, descripcion)
            if (res.isSuccess) {
                _uiState.update { it.copy(successMessage = "Configuración '$clave' guardada") }
                cargarDatosAdmin()
            } else {
                _uiState.update { it.copy(errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun validarCorreo(correo: String): String? {
            val c = correo.trim()
            return when {
                c.isBlank() -> "El correo electrónico es obligatorio"
                !EMAIL_REGEX.matches(c) -> "Ingresa un correo electrónico válido"
                else -> null
            }
        }

        fun validarPasswordSegura(password: String): String? {
            return when {
                password.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
                !password.any { it.isDigit() } && !password.any { !it.isLetterOrDigit() } ->
                    "Incluye al menos un número o símbolo para mayor seguridad"
                else -> null
            }
        }
    }
}

class AuthViewModelFactory(
    private val authRepository: AuthRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(authRepository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
