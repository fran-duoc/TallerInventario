package com.taller.inventario.ui.operaciones

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.local.VentaEntity
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.data.remote.dto.DetalleVentaDto
import com.taller.inventario.ui.theme.StockEmptyContainer
import com.taller.inventario.ui.theme.StockEmptyOnContainer
import com.taller.inventario.ui.theme.StockNormalContainer
import com.taller.inventario.ui.theme.StockNormalOnContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumoInternoScreen(
    viewModel: OperacionesViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val puedeCrear = session?.tienePermiso(Permisos.CONSUMOS_CREAR) == true
    var tabIndex by remember { mutableIntStateOf(if (puedeCrear) 0 else 1) }
    var expProd by remember { mutableStateOf(false) }
    var prodSel by remember { mutableStateOf<ProductoEntity?>(null) }
    var cantidadText by remember { mutableStateOf("1") }
    var motivo by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var confirmarDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (puedeCrear) {
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Registrar Consumo") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Historial (${state.consumos.size})") })
                }
            }

            if (tabIndex == 0 && puedeCrear) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Consumo Interno de Taller", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Responsable: ${session?.nombre ?: "Operario"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            ExposedDropdownMenuBox(expanded = expProd, onExpandedChange = { expProd = !expProd }) {
                                OutlinedTextField(
                                    value = prodSel?.let { "${it.codigo} - ${it.nombre} (Stock: ${it.cantidad})" } ?: "Seleccionar producto *",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Producto *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expProd) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expProd, onDismissRequest = { expProd = false }) {
                                    state.productos.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text("${p.codigo} • ${p.nombre} (Disp: ${p.cantidad})") },
                                            onClick = { prodSel = p; expProd = false }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = cantidadText,
                                onValueChange = { cantidadText = it.filter(Char::isDigit) },
                                label = { Text("Cantidad utilizada *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = motivo,
                                onValueChange = { motivo = it },
                                label = { Text("Motivo del consumo / servicio *") },
                                placeholder = { Text("Ej: Mantención vehículo patente XXXX-12") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = observaciones,
                                onValueChange = { observaciones = it },
                                label = { Text("Observaciones (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { confirmarDialog = true },
                                enabled = !state.isLoading,
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Confirmar Consumo Interno", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.consumos.isEmpty()) {
                        item { Text("No hay consumos internos registrados", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(state.consumos, key = { it.operationId }) { c ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${c.productoCodigo} • ${c.productoNombre}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text("-${c.cantidad} un.", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                                    }
                                    Text("Motivo: ${c.motivo}", style = MaterialTheme.typography.bodySmall)
                                    Text("Responsable: ${c.usuarioResponsable}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmarDialog) {
        AlertDialog(
            onDismissRequest = { confirmarDialog = false },
            title = { Text("Confirmar Consumo") },
            text = { Text("Se descontarán $cantidadText unidades de '${prodSel?.nombre ?: ""}' del inventario.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDialog = false
                    viewModel.registrarConsumo(prodSel, cantidadText, motivo, observaciones, session?.nombre ?: "Bodega") {
                        cantidadText = "1"
                        motivo = ""
                        observaciones = ""
                        tabIndex = 1
                    }
                }) { Text("Confirmar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarDialog = false }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevolucionesScreen(
    viewModel: OperacionesViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val puedeCrear = session?.tienePermiso(Permisos.DEVOLUCIONES_CREAR) == true
    var tabIndex by remember { mutableIntStateOf(if (puedeCrear) 0 else 1) }

    var expVenta by remember { mutableStateOf(false) }
    var ventaSel by remember { mutableStateOf<VentaEntity?>(null) }
    var expDetalle by remember { mutableStateOf(false) }
    var detalleSel by remember { mutableStateOf<DetalleVentaDto?>(null) }
    var cantidadText by remember { mutableStateOf("1") }
    var motivo by remember { mutableStateOf("") }
    var estadoProducto by remember { mutableStateOf("BUEN_ESTADO") }
    var confirmarDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (puedeCrear) {
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Nueva Devolución") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Historial (${state.devoluciones.size})") })
                }
            }

            if (tabIndex == 0 && puedeCrear) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Registrar Devolución de Venta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                            ExposedDropdownMenuBox(expanded = expVenta, onExpandedChange = { expVenta = !expVenta }) {
                                OutlinedTextField(
                                    value = ventaSel?.let { "${it.numeroBoleta} • ${it.clienteNombre}" } ?: "Seleccionar venta *",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Venta original *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expVenta) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expVenta, onDismissRequest = { expVenta = false }) {
                                    state.ventas.forEach { v ->
                                        DropdownMenuItem(
                                            text = { Text("${v.numeroBoleta} • ${v.clienteNombre} (${v.estado})") },
                                            onClick = {
                                                ventaSel = v
                                                detalleSel = null
                                                expVenta = false
                                            }
                                        )
                                    }
                                }
                            }

                            val detallesVenta = ventaSel?.let { viewModel.parseDetallesVenta(it) }.orEmpty()
                            ExposedDropdownMenuBox(expanded = expDetalle, onExpandedChange = { if (ventaSel != null) expDetalle = !expDetalle }) {
                                OutlinedTextField(
                                    value = detalleSel?.let { "${it.productoNombre} (Pend: ${it.cantidad - it.cantidadDevuelta})" } ?: "Seleccionar producto vendido *",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Producto vendido *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expDetalle) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expDetalle, onDismissRequest = { expDetalle = false }) {
                                    detallesVenta.filter { it.cantidad - it.cantidadDevuelta > 0 }.forEach { det ->
                                        DropdownMenuItem(
                                            text = { Text("${det.productoCodigo} • ${det.productoNombre} (Disp: ${det.cantidad - det.cantidadDevuelta})") },
                                            onClick = { detalleSel = det; expDetalle = false }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = cantidadText,
                                onValueChange = { cantidadText = it.filter(Char::isDigit) },
                                label = { Text("Cantidad devuelta *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = motivo,
                                onValueChange = { motivo = it },
                                label = { Text("Motivo de devolución *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Estado del producto devuelto:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = estadoProducto == "BUEN_ESTADO",
                                    onClick = { estadoProducto = "BUEN_ESTADO" },
                                    label = { Text("Buen estado (Reingresa stock)") }
                                )
                                FilterChip(
                                    selected = estadoProducto == "DANADO",
                                    onClick = { estadoProducto = "DANADO" },
                                    label = { Text("Dañado (No reingresa)") }
                                )
                            }

                            Button(
                                onClick = { confirmarDialog = true },
                                enabled = !state.isLoading && ventaSel != null && detalleSel != null,
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Confirmar Devolución", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.devoluciones.isEmpty()) {
                        item { Text("No hay devoluciones registradas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(state.devoluciones, key = { it.operationId }) { dev ->
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${dev.numeroBoleta} • ${dev.productoNombre}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(
                                            color = if (dev.reincorporadoAlStock) StockNormalContainer else StockEmptyContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (dev.reincorporadoAlStock) "+${dev.cantidad} Reincorporado" else "${dev.cantidad} Dañado",
                                                color = if (dev.reincorporadoAlStock) StockNormalOnContainer else StockEmptyOnContainer,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text("Motivo: ${dev.motivo}", style = MaterialTheme.typography.bodySmall)
                                    Text("Responsable: ${dev.usuarioResponsable}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmarDialog) {
        AlertDialog(
            onDismissRequest = { confirmarDialog = false },
            title = { Text("Confirmar Devolución") },
            text = {
                val efecto = if (estadoProducto == "BUEN_ESTADO") "se reincorporarán $cantidadText unidades al stock." else "NO se reincorporarán al stock disponible (producto dañado)."
                Text("Para la venta ${ventaSel?.numeroBoleta}, $efecto")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDialog = false
                    viewModel.registrarDevolucion(ventaSel, detalleSel, cantidadText, motivo, estadoProducto, session?.nombre ?: "Bodega") {
                        cantidadText = "1"
                        motivo = ""
                        detalleSel = null
                        tabIndex = 1
                    }
                }) { Text("Confirmar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarDialog = false }) { Text("Cancelar") } }
        )
    }
}
