package com.taller.inventario.ui.operaciones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.taller.inventario.data.local.*
import com.taller.inventario.data.remote.dto.*
import com.taller.inventario.data.repository.CatalogosRepository
import com.taller.inventario.data.repository.OperacionesRepository
import com.taller.inventario.data.repository.ProductoRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CarritoVentaItem(
    val producto: ProductoEntity,
    val cantidad: Int
) {
    val subtotal: Double get() = producto.precioVenta * cantidad
}

data class CarritoIngresoItem(
    val producto: ProductoEntity,
    val cantidad: Int,
    val costoUnitario: Double
) {
    val subtotal: Double get() = costoUnitario * cantidad
}

data class OperacionesUiState(
    val productos: List<ProductoEntity> = emptyList(),
    val proveedores: List<ProveedorEntity> = emptyList(),
    val clientes: List<ClienteEntity> = emptyList(),
    val ventas: List<VentaEntity> = emptyList(),
    val ingresos: List<IngresoEntity> = emptyList(),
    val consumos: List<ConsumoInternoEntity> = emptyList(),
    val devoluciones: List<DevolucionEntity> = emptyList(),
    val movimientos: List<MovimientoEntity> = emptyList(),
    val reposicionGrupos: List<ReposicionProveedorGroupDto> = emptyList(),
    val pendientesSyncCount: Int = 0,

    // Carrito Venta
    val carritoVenta: List<CarritoVentaItem> = emptyList(),
    val ventaEsMostrador: Boolean = true,
    val ventaClienteSeleccionado: ClienteEntity? = null,
    val ventaClienteMostradorNombre: String = "",
    val ventaObservaciones: String = "",

    // Carrito Ingreso
    val carritoIngreso: List<CarritoIngresoItem> = emptyList(),
    val ingresoProveedor: ProveedorEntity? = null,
    val ingresoReferencia: String = "",
    val ingresoObservaciones: String = "",

    // Filtros Movimientos
    val filtroTipoMovimiento: String? = null,
    val busquedaMovimiento: String = "",

    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val totalProductos: Int get() = productos.size
    val stockTotal: Int get() = productos.sumOf { it.cantidad }
    val productosBajoStock: List<ProductoEntity> get() = productos.filter { it.cantidad <= it.stockMinimo }
    val productosAgotados: List<ProductoEntity> get() = productos.filter { it.cantidad <= 0 }
    val totalCarritoVenta: Double get() = carritoVenta.sumOf { it.subtotal }
    val totalCarritoIngreso: Double get() = carritoIngreso.sumOf { it.subtotal }
}

class OperacionesViewModel(
    private val operacionesRepository: OperacionesRepository,
    private val productoRepository: ProductoRepository,
    private val catalogosRepository: CatalogosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OperacionesUiState())
    val uiState: StateFlow<OperacionesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                productoRepository.getAllProductos(),
                catalogosRepository.observeProveedores(),
                catalogosRepository.observeClientes(),
                operacionesRepository.observeVentas(),
                operacionesRepository.observeIngresos()
            ) { prods, provs, clis, vents, ings ->
                listOf(prods, provs, clis, vents, ings)
            }.collect { d ->
                @Suppress("UNCHECKED_CAST")
                _uiState.update {
                    it.copy(
                        productos = d[0] as List<ProductoEntity>,
                        proveedores = d[1] as List<ProveedorEntity>,
                        clientes = d[2] as List<ClienteEntity>,
                        ventas = d[3] as List<VentaEntity>,
                        ingresos = d[4] as List<IngresoEntity>
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                operacionesRepository.observeConsumos(),
                operacionesRepository.observeDevoluciones(),
                operacionesRepository.observeMovimientos(),
                operacionesRepository.observePendientesCount()
            ) { cons, devs, movs, pend ->
                listOf(cons, devs, movs, pend)
            }.collect { d ->
                @Suppress("UNCHECKED_CAST")
                _uiState.update {
                    it.copy(
                        consumos = d[0] as List<ConsumoInternoEntity>,
                        devoluciones = d[1] as List<DevolucionEntity>,
                        movimientos = d[2] as List<MovimientoEntity>,
                        pendientesSyncCount = d[3] as Int
                    )
                }
            }
        }
    }

    fun limpiarMensajes() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }

    fun sincronizarTodo() {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val res = operacionesRepository.sincronizarTodo()
            catalogosRepository.refrescarProveedores()
            catalogosRepository.refrescarClientes()
            catalogosRepository.refrescarUbicaciones()
            cargarReposicion()
            _uiState.update {
                if (res.isSuccess) it.copy(isSyncing = false, successMessage = res.getOrNull())
                else it.copy(isSyncing = false, errorMessage = res.exceptionOrNull()?.message)
            }
        }
    }

    fun refrescarInicial() {
        viewModelScope.launch {
            operacionesRepository.refrescarTodoDesdeBackend()
            catalogosRepository.refrescarProveedores()
            catalogosRepository.refrescarClientes()
            catalogosRepository.refrescarUbicaciones()
            cargarReposicion()
        }
    }

    // --- Ventas ---

    fun setVentaEsMostrador(esMostrador: Boolean) = _uiState.update {
        it.copy(ventaEsMostrador = esMostrador, ventaClienteSeleccionado = if (esMostrador) null else it.ventaClienteSeleccionado)
    }
    fun setVentaClienteSeleccionado(cliente: ClienteEntity?) = _uiState.update { it.copy(ventaClienteSeleccionado = cliente) }
    fun setVentaMostradorNombre(nombre: String) = _uiState.update { it.copy(ventaClienteMostradorNombre = nombre) }
    fun setVentaObservaciones(obs: String) = _uiState.update { it.copy(ventaObservaciones = obs) }

    fun agregarProductoAVenta(producto: ProductoEntity, cantidad: Int) {
        if (cantidad <= 0) {
            _uiState.update { it.copy(errorMessage = "La cantidad debe ser mayor a 0") }
            return
        }
        val actual = _uiState.value.carritoVenta.toMutableList()
        val idx = actual.indexOfFirst { it.producto.codigo == producto.codigo }
        val nuevaCant = if (idx >= 0) actual[idx].cantidad + cantidad else cantidad
        if (nuevaCant > producto.cantidad) {
            _uiState.update { it.copy(errorMessage = "Stock insuficiente para ${producto.nombre} (Disponible: ${producto.cantidad})") }
            return
        }
        if (idx >= 0) actual[idx] = CarritoVentaItem(producto, nuevaCant)
        else actual.add(CarritoVentaItem(producto, nuevaCant))
        _uiState.update { it.copy(carritoVenta = actual, errorMessage = null) }
    }

    fun quitarProductoDeVenta(codigo: String) {
        _uiState.update { st -> st.copy(carritoVenta = st.carritoVenta.filterNot { it.producto.codigo == codigo }) }
    }

    fun confirmarVenta(vendedorCorreo: String, vendedorNombre: String, onSuccess: (VentaEntity) -> Unit = {}) {
        val s = _uiState.value
        if (s.isLoading) return
        if (s.carritoVenta.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Agrega al menos un producto a la venta") }
            return
        }
        if (!s.ventaEsMostrador && s.ventaClienteSeleccionado == null) {
            _uiState.update { it.copy(errorMessage = "Selecciona un cliente registrado o marca Venta rápida / Mostrador") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cli = s.ventaClienteSeleccionado
            val res = operacionesRepository.registrarVenta(
                clienteId = cli?.let { it.remoteId ?: it.id },
                clienteNombre = if (s.ventaEsMostrador) s.ventaClienteMostradorNombre.ifBlank { "Cliente Mostrador" } else cli?.nombre,
                esMostrador = s.ventaEsMostrador,
                observaciones = s.ventaObservaciones.ifBlank { null },
                items = s.carritoVenta.map { ItemVentaRequestDto(it.producto.codigo, it.cantidad) },
                vendedorCorreo = vendedorCorreo,
                vendedorNombre = vendedorNombre
            )
            if (res.isSuccess) {
                val venta = res.getOrThrow()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        carritoVenta = emptyList(),
                        ventaClienteMostradorNombre = "",
                        ventaObservaciones = "",
                        successMessage = "Venta ${venta.numeroBoleta} registrada"
                    )
                }
                onSuccess(venta)
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message) }
            }
        }
    }

    // --- Ingresos / Compras ---

    fun setIngresoProveedor(prov: ProveedorEntity?) = _uiState.update { it.copy(ingresoProveedor = prov) }
    fun setIngresoReferencia(ref: String) = _uiState.update { it.copy(ingresoReferencia = ref) }
    fun setIngresoObservaciones(obs: String) = _uiState.update { it.copy(ingresoObservaciones = obs) }

    fun agregarProductoAIngreso(producto: ProductoEntity, cantidad: Int, costoUnitario: Double) {
        if (cantidad <= 0) {
            _uiState.update { it.copy(errorMessage = "La cantidad ingresada debe ser mayor a 0") }
            return
        }
        if (costoUnitario < 0) {
            _uiState.update { it.copy(errorMessage = "El costo de compra debe ser >= 0") }
            return
        }
        val actual = _uiState.value.carritoIngreso.toMutableList()
        val idx = actual.indexOfFirst { it.producto.codigo == producto.codigo }
        if (idx >= 0) {
            val prev = actual[idx]
            actual[idx] = CarritoIngresoItem(producto, prev.cantidad + cantidad, costoUnitario)
        } else {
            actual.add(CarritoIngresoItem(producto, cantidad, costoUnitario))
        }
        _uiState.update { it.copy(carritoIngreso = actual, errorMessage = null) }
    }

    fun quitarProductoDeIngreso(codigo: String) {
        _uiState.update { st -> st.copy(carritoIngreso = st.carritoIngreso.filterNot { it.producto.codigo == codigo }) }
    }

    fun confirmarIngreso(usuarioResponsable: String) {
        val s = _uiState.value
        if (s.isLoading) return
        val prov = s.ingresoProveedor
        if (prov == null) {
            _uiState.update { it.copy(errorMessage = "Selecciona un proveedor") }
            return
        }
        if (s.carritoIngreso.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Agrega al menos un producto al ingreso") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = operacionesRepository.registrarIngreso(
                proveedorCodigo = prov.codigo,
                proveedorNombre = prov.nombreComercial,
                numeroReferencia = s.ingresoReferencia.ifBlank { null },
                observaciones = s.ingresoObservaciones.ifBlank { null },
                items = s.carritoIngreso.map { ItemIngresoRequestDto(it.producto.codigo, it.cantidad, it.costoUnitario) },
                usuarioResponsable = usuarioResponsable
            )
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(
                        isLoading = false,
                        carritoIngreso = emptyList(),
                        ingresoReferencia = "",
                        ingresoObservaciones = "",
                        successMessage = "Ingreso ${res.getOrNull()?.numeroReferencia} confirmado"
                    )
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    // --- Consumo Interno ---

    fun registrarConsumo(
        producto: ProductoEntity?,
        cantidadText: String,
        motivo: String,
        observaciones: String,
        usuarioResponsable: String,
        onDone: () -> Unit
    ) {
        if (_uiState.value.isLoading) return
        if (producto == null) {
            _uiState.update { it.copy(errorMessage = "Selecciona un producto") }
            return
        }
        val cant = cantidadText.toIntOrNull()
        if (cant == null || cant <= 0) {
            _uiState.update { it.copy(errorMessage = "La cantidad debe ser un entero mayor que 0") }
            return
        }
        if (cant > producto.cantidad) {
            _uiState.update { it.copy(errorMessage = "Stock insuficiente. Disponible: ${producto.cantidad}") }
            return
        }
        if (motivo.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Indica el motivo del consumo interno") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = operacionesRepository.registrarConsumo(
                productoCodigo = producto.codigo,
                cantidad = cant,
                motivo = motivo,
                observaciones = observaciones.ifBlank { null },
                usuarioResponsable = usuarioResponsable
            )
            _uiState.update {
                if (res.isSuccess) {
                    onDone()
                    it.copy(isLoading = false, successMessage = "Consumo interno registrado")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    // --- Devoluciones ---

    fun parseDetallesVenta(venta: VentaEntity): List<DetalleVentaDto> =
        operacionesRepository.parseDetallesVenta(venta.detallesJson)

    fun parseDetallesIngreso(ingreso: IngresoEntity): List<DetalleIngresoDto> =
        operacionesRepository.parseDetallesIngreso(ingreso.detallesJson)

    fun registrarDevolucion(
        venta: VentaEntity?,
        detalle: DetalleVentaDto?,
        cantidadText: String,
        motivo: String,
        estadoProducto: String, // BUEN_ESTADO | DANADO
        usuarioResponsable: String,
        onDone: () -> Unit
    ) {
        if (_uiState.value.isLoading) return
        if (venta == null || detalle == null) {
            _uiState.update { it.copy(errorMessage = "Selecciona una venta y un producto vendido") }
            return
        }
        val cant = cantidadText.toIntOrNull()
        val maxDevolver = detalle.cantidad - detalle.cantidadDevuelta
        if (cant == null || cant <= 0) {
            _uiState.update { it.copy(errorMessage = "La cantidad devuelta debe ser mayor que 0") }
            return
        }
        if (cant > maxDevolver) {
            _uiState.update { it.copy(errorMessage = "No puedes devolver más de $maxDevolver unidades pendientes") }
            return
        }
        if (motivo.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Indica el motivo de la devolución") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = operacionesRepository.registrarDevolucion(
                ventaLocal = venta,
                productoCodigo = detalle.productoCodigo,
                cantidad = cant,
                motivo = motivo,
                estadoProducto = estadoProducto,
                usuarioResponsable = usuarioResponsable
            )
            _uiState.update {
                if (res.isSuccess) {
                    onDone()
                    val reing = if (estadoProducto == "BUEN_ESTADO") " (stock reincorporado)" else " (dañado, sin reingreso a stock)"
                    it.copy(isLoading = false, successMessage = "Devolución registrada$reing")
                } else {
                    it.copy(isLoading = false, errorMessage = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    // --- Movimientos y Reposición ---

    fun setFiltroTipoMovimiento(tipo: String?) = _uiState.update { it.copy(filtroTipoMovimiento = tipo) }
    fun setBusquedaMovimiento(q: String) = _uiState.update { it.copy(busquedaMovimiento = q) }

    fun cargarReposicion() {
        viewModelScope.launch {
            val res = operacionesRepository.obtenerReposicionAgrupada()
            if (res.isSuccess) {
                _uiState.update { it.copy(reposicionGrupos = res.getOrDefault(emptyList())) }
            }
        }
    }
}

class OperacionesViewModelFactory(
    private val operacionesRepository: OperacionesRepository,
    private val productoRepository: ProductoRepository,
    private val catalogosRepository: CatalogosRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OperacionesViewModel::class.java)) {
            return OperacionesViewModel(operacionesRepository, productoRepository, catalogosRepository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
