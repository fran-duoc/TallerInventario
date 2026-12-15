package com.taller.inventario.ui.producto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taller.inventario.ui.producto.components.ProductCard
import com.taller.inventario.ui.producto.components.QrScannerDialog
import com.taller.inventario.util.NotificationHelper

private val CATEGORIAS_FILTRO = listOf(
    "Todos",
    "Aceites y Lubricantes",
    "Filtros",
    "Frenos",
    "Encendido",
    "Accesorios",
    "Bajo Stock / Crítico"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaProductosScreen(
    viewModel: ProductoViewModel,
    onNavigateToForm: (String?) -> Unit,
    onNavigateToVin: () -> Unit = {},
    modifier: Modifier = Modifier,
    puedeGestionar: Boolean = true,
    showTopBar: Boolean = true,
    onAgregarACompra: ((com.taller.inventario.data.local.ProductoEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Mensajes flotantes informativos o de error
    LaunchedEffect(state.userMessage) {
        state.userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limpiarMensajes()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limpiarMensajes()
        }
    }

    LaunchedEffect(state.syncMessage) {
        state.syncMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Taller Automotriz",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Taller Puente Alto",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Gestión de Inventario & Repuestos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onNavigateToVin) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = "Consulta VIN / Vehículos",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.sincronizarConBackend() },
                            enabled = !state.isSyncing
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sincronizar con servidor",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val critico = state.productos.firstOrNull { it.cantidad <= it.stockMinimo }
                                    ?: state.productos.firstOrNull()
                                if (critico != null) {
                                    NotificationHelper.emitirAlertaStock(
                                        context = context,
                                        nombreProducto = critico.nombre,
                                        codigo = critico.codigo,
                                        cantidadActual = critico.cantidad,
                                        reposicionSugerida = critico.cantidadSugeridaReposicion
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Disparar Alerta Nativa de Stock",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        floatingActionButton = {
            if (puedeGestionar) {
                FloatingActionButton(
                    onClick = {
                        viewModel.iniciarCreacion()
                        onNavigateToForm(null)
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Agregar nuevo repuesto"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Barra de Búsqueda Interactiva con Botón de Acceso Rápido para Escáner QR (Cámara Nativa)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Buscar por código, nombre o marca...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpiar búsqueda"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Botón directo para escanear código QR / Barras con CameraX (Recurso Nativo 1)
                IconButton(
                    onClick = { viewModel.abrirScanner(ScannerTarget.BUSQUEDA) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Escanear repuesto con cámara",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Carrusel Horizontal de Filtros por Categoría
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CATEGORIAS_FILTRO.forEach { cat ->
                    val isSelected = if (cat == "Todos") {
                        state.filtroCategoria == null
                    } else {
                        state.filtroCategoria == cat
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (cat == "Todos") {
                                viewModel.onCategoriaFilterChange(null)
                            } else {
                                viewModel.onCategoriaFilterChange(if (isSelected) null else cat)
                            }
                        },
                        label = {
                            Text(
                                text = cat,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = if (cat == "Bajo Stock / Crítico") {
                            {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Bajo stock",
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Resumen de Registros con Animación de Alerta y filtro activo de proveedor
            if (!state.filtroProveedor.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.onProveedorFilterChange(null) },
                        label = { Text("Proveedor: ${state.filtroProveedor}") },
                        trailingIcon = { Icon(Icons.Default.Clear, contentDescription = "Quitar filtro proveedor", modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.productos.size} repuesto(s) listados",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val bajoStockCount = state.productos.count { it.cantidad <= it.stockMinimo }
                AnimatedVisibility(
                    visible = bajoStockCount > 0,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = "⚠️ $bajoStockCount con atención requerida",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Lista Reactiva con LazyColumn
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (state.productos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Sin repuestos",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No se encontraron repuestos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.searchQuery.isNotBlank() || state.filtroCategoria != null) {
                                "Intenta ajustar los criterios de búsqueda o filtros seleccionados."
                            } else {
                                "Presiona el botón '+' para registrar el primer producto automotriz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.productos,
                        key = { it.codigo }
                    ) { producto ->
                        ProductCard(
                            producto = producto,
                            puedeGestionar = puedeGestionar,
                            onCardClick = { viewModel.seleccionarProductoDetalle(it) },
                            onEditClick = { codigo ->
                                viewModel.cargarProductoParaEdicion(codigo)
                                onNavigateToForm(codigo)
                            },
                            onDeleteClick = { viewModel.solicitarEliminacion(it) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo de Confirmación de Eliminación
    if (state.mostrarDialogoEliminar && state.productoAEliminar != null) {
        val prod = state.productoAEliminar!!
        AlertDialog(
            onDismissRequest = { viewModel.cancelarEliminacion() },
            title = {
                Text(
                    text = "Confirmar Eliminación",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "¿Está seguro de eliminar del inventario el repuesto '${prod.nombre}' (Código: ${prod.codigo})?\n\nEsta operación removerá permanentemente el registro de Room."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmarEliminacion() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelarEliminacion() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo de Detalle del Producto
    state.productoDetalle?.let { det ->
        AlertDialog(
            onDismissRequest = { viewModel.seleccionarProductoDetalle(null) },
            title = { Text(det.nombre, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Código: ${det.codigo}", fontWeight = FontWeight.SemiBold)
                    Text("Marca: ${det.marca} • Categoría: ${det.categoria}")
                    Text("Stock actual: ${det.cantidad} ${det.unidadMedida} (Mín: ${det.stockMinimo})")
                    Text("Estado: ${det.estadoInventario.etiqueta}")
                    Text("Ubicación: ${det.ubicacionCompleta.ifBlank { "Sin asignar" }}")
                    Text("Proveedor: ${det.proveedorNombre}")
                    Text("Precio venta: $${det.precioVenta.toInt()} | Costo: $${det.precioCompra.toInt()}")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onAgregarACompra != null && det.cantidad > 0) {
                        TextButton(onClick = {
                            viewModel.seleccionarProductoDetalle(null)
                            onAgregarACompra(det)
                        }) { Text("Comprar (1 un.)", fontWeight = FontWeight.Bold) }
                    }
                    TextButton(onClick = { viewModel.seleccionarProductoDetalle(null) }) { Text("Cerrar") }
                }
            }
        )
    }

    // Modal de Escaneo Nativo (CameraX + ML Kit)
    if (state.mostrarScanner) {
        QrScannerDialog(
            onCodigoDetectado = { codigo ->
                viewModel.onCodigoEscaneado(codigo)
            },
            onDismiss = {
                viewModel.cerrarScanner()
            }
        )
    }
}
