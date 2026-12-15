package com.taller.inventario.ui.catalogos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.taller.inventario.data.local.ClienteEntity
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.local.ProveedorEntity
import com.taller.inventario.data.local.UbicacionEntity
import com.taller.inventario.data.local.VentaEntity
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository
import com.taller.inventario.ui.auth.AuthViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CatalogosUiState(
    val proveedores: List<ProveedorEntity> = emptyList(),
    val clientes: List<ClienteEntity> = emptyList(),
    val ubicaciones: List<UbicacionEntity> = emptyList(),
    val productos: List<ProductoEntity> = emptyList(),
    val ventas: List<VentaEntity> = emptyList(),
    val busquedaCliente: String = "",
    val busquedaBodega: String = "",
    val proveedorFiltro: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class CatalogosViewModel(
    private val catalogosRepository: CatalogosRepository,
    private val productoRepository: ProductoRepository,
    private val operacionesRepository: OperacionesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogosUiState())
    val uiState: StateFlow<CatalogosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogosRepository.observeProveedores(),
                catalogosRepository.observeClientes(),
                catalogosRepository.observeUbicaciones(),
                productoRepository.getAllProductos(),
                operacionesRepository.observeVentas()
            ) { provs, clis, ubis, prods, vents ->
                listOf(provs, clis, ubis, prods, vents)
            }.collect { data ->
                @Suppress("UNCHECKED_CAST")
                _uiState.update {
                    it.copy(
                        proveedores = data[0] as List<ProveedorEntity>,
                        clientes = data[1] as List<ClienteEntity>,
                        ubicaciones = data[2] as List<UbicacionEntity>,
                        productos = data[3] as List<ProductoEntity>,
                        ventas = data[4] as List<VentaEntity>
                    )
                }
            }
        }
    }

    fun refrescarCatalogos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            catalogosRepository.refrescarProveedores()
            catalogosRepository.refrescarClientes()
            catalogosRepository.refrescarUbicaciones()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onBusquedaClienteChange(q: String) = _uiState.update { it.copy(busquedaCliente = q) }
    fun onBusquedaBodegaChange(q: String) = _uiState.update { it.copy(busquedaBodega = q) }
    fun onProveedorFiltroChange(codigo: String?) = _uiState.update { it.copy(proveedorFiltro = codigo) }
    fun limpiarMensajes() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }

    fun guardarProveedor(
        codigo: String,
        nombreComercial: String,
        correo: String,
        telefono: String,
        categorias: String,
        activo: Boolean,
        esEdicion: Boolean,
        onDone: () -> Unit
    ) {
        if (codigo.isBlank() || nombreComercial.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Código y nombre comercial son obligatorios") }
            return
        }
        AuthViewModel.validarCorreo(correo)?.let { err ->
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val entity = ProveedorEntity(
                codigo = codigo.trim().uppercase(),
                nombreComercial = nombreComercial.trim(),
                correo = correo.trim(),
                telefono = telefono.trim(),
                categoriasAsociadas = categorias.trim(),
                activo = activo
            )
            val res = catalogosRepository.guardarProveedor(entity, esEdicion)
            _uiState.update {
                if (res.isSuccess) {
                    onDone()
                    it.copy(isLoading = false, successMessage = "Proveedor guardado correctamente")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun asociarProductoAProveedor(proveedorCodigo: String, productoCodigo: String) {
        viewModelScope.launch {
            val res = catalogosRepository.asociarProductoAProveedor(proveedorCodigo, productoCodigo)
            _uiState.update {
                if (res.isSuccess) it.copy(successMessage = "Producto $productoCodigo asociado al proveedor")
                else it.copy(errorMessage = res.exceptionOrNull()?.message)
            }
        }
    }

    fun guardarCliente(
        existente: ClienteEntity?,
        rutODni: String,
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String,
        onDone: () -> Unit
    ) {
        if (nombre.isBlank()) {
            _uiState.update { it.copy(errorMessage = "El nombre del cliente es obligatorio") }
            return
        }
        if (correo.isNotBlank()) {
            AuthViewModel.validarCorreo(correo)?.let { err ->
                _uiState.update { it.copy(errorMessage = err) }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val entity = (existente ?: ClienteEntity(nombre = nombre.trim())).copy(
                rutODni = rutODni.trim(),
                nombre = nombre.trim(),
                correo = correo.trim(),
                telefono = telefono.trim(),
                direccion = direccion.trim()
            )
            val res = catalogosRepository.guardarCliente(entity)
            _uiState.update {
                if (res.isSuccess) {
                    onDone()
                    it.copy(isLoading = false, successMessage = "Cliente guardado correctamente")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun reubicarProducto(
        productoCodigo: String,
        zona: String,
        estante: String,
        repisa: String,
        observaciones: String,
        responsable: String,
        onDone: () -> Unit
    ) {
        if (zona.isBlank() || estante.isBlank() || repisa.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Zona, Estante y Repisa son obligatorios") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = catalogosRepository.asignarUbicacionProducto(
                productoCodigo = productoCodigo,
                zona = zona,
                estante = estante,
                repisa = repisa,
                observaciones = observaciones,
                responsable = responsable
            )
            _uiState.update {
                if (res.isSuccess) {
                    onDone()
                    it.copy(isLoading = false, successMessage = "Ubicación actualizada para $productoCodigo")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun ventasDeCliente(cliente: ClienteEntity): List<VentaEntity> {
        val targetId = cliente.remoteId ?: cliente.id
        return _uiState.value.ventas.filter {
            it.clienteId == targetId || it.clienteNombre.equals(cliente.nombre, ignoreCase = true)
        }
    }
}

class CatalogosViewModelFactory(
    private val catalogosRepository: CatalogosRepository,
    private val productoRepository: ProductoRepository,
    private val operacionesRepository: OperacionesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CatalogosViewModel::class.java)) {
            return CatalogosViewModel(catalogosRepository, productoRepository, operacionesRepository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
