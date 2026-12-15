package com.taller.inventario.ui.operaciones

import androidx.compose.foundation.clickable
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
import com.taller.inventario.data.local.IngresoEntity
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.UsuarioSession
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngresosScreen(
    viewModel: OperacionesViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val puedeCrear = session?.tienePermiso(Permisos.INGRESOS_CREAR) == true
    var tabIndex by remember { mutableIntStateOf(if (puedeCrear) 0 else 1) }
    var expProveedor by remember { mutableStateOf(false) }
    var prodBusq by remember { mutableStateOf("") }
    var prodSeleccionado by remember { mutableStateOf<ProductoEntity?>(null) }
    var cantidadText by remember { mutableStateOf("5") }
    var costoText by remember { mutableStateOf("") }
    var confirmarDialog by remember { mutableStateOf(false) }
    var ingresoDetalle by remember { mutableStateOf<IngresoEntity?>(null) }

    val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply { maximumFractionDigits = 0 }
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
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Registrar Ingreso") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Historial (${state.ingresos.size})") })
                }
            }

            if (tabIndex == 0 && puedeCrear) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Datos de Compra / Recepción", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            ExposedDropdownMenuBox(expanded = expProveedor, onExpandedChange = { expProveedor = !expProveedor }) {
                                OutlinedTextField(
                                    value = state.ingresoProveedor?.nombreComercial ?: "Seleccionar proveedor *",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Proveedor *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expProveedor) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expProveedor, onDismissRequest = { expProveedor = false }) {
                                    state.proveedores.forEach { p ->
                                        DropdownMenuItem(text = { Text("${p.codigo} • ${p.nombreComercial}") }, onClick = {
                                            viewModel.setIngresoProveedor(p)
                                            expProveedor = false
                                        })
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = state.ingresoReferencia,
                                onValueChange = viewModel::setIngresoReferencia,
                                label = { Text("N° Factura / Referencia Compra") },
                                placeholder = { Text("Ej: FAC-4589") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Productos Recibidos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = prodBusq,
                                onValueChange = { prodBusq = it },
                                label = { Text("Buscar producto") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            state.productos.filter {
                                prodBusq.isBlank() || it.nombre.contains(prodBusq, true) || it.codigo.contains(prodBusq, true)
                            }.take(5).forEach { prod ->
                                val sel = prodSeleccionado?.codigo == prod.codigo
                                Surface(
                                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        prodSeleccionado = prod
                                        costoText = prod.precioCompra.toInt().toString()
                                    }
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${prod.codigo} • ${prod.nombre} (Stock: ${prod.cantidad})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = cantidadText,
                                    onValueChange = { cantidadText = it.filter(Char::isDigit) },
                                    label = { Text("Cantidad *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = costoText,
                                    onValueChange = { costoText = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Costo Unit. ($) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    prodSeleccionado?.let {
                                        viewModel.agregarProductoAIngreso(it, cantidadText.toIntOrNull() ?: 0, costoText.toDoubleOrNull() ?: -1.0)
                                    }
                                },
                                enabled = prodSeleccionado != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Agregar al Ingreso")
                            }
                        }
                    }

                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Resumen del Ingreso", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            state.carritoIngreso.forEach { item ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.producto.nombre, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("+${item.cantidad} x ${clp.format(item.costoUnitario)} = ${clp.format(item.subtotal)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { viewModel.quitarProductoDeIngreso(item.producto.codigo) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            if (state.carritoIngreso.isNotEmpty()) {
                                HorizontalDivider()
                                Text("Costo Total: ${clp.format(state.totalCarritoIngreso)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            OutlinedTextField(
                                value = state.ingresoObservaciones,
                                onValueChange = viewModel::setIngresoObservaciones,
                                label = { Text("Observaciones") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { confirmarDialog = true },
                                enabled = state.carritoIngreso.isNotEmpty() && state.ingresoProveedor != null && !state.isLoading,
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Confirmar Ingreso y Aumentar Stock", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.ingresos.isEmpty()) {
                        item { Text("No hay ingresos registrados", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(state.ingresos, key = { it.operationId }) { ing ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth().clickable { ingresoDetalle = ing }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(ing.numeroReferencia, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(clp.format(ing.costoTotal), fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("Proveedor: ${ing.proveedorNombre}", style = MaterialTheme.typography.bodySmall)
                                    Text("Responsable: ${ing.usuarioResponsable}", style = MaterialTheme.typography.labelSmall)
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
            title = { Text("Confirmar Ingreso") },
            text = { Text("Se sumarán ${state.carritoIngreso.sumOf { it.cantidad }} unidades al inventario desde ${state.ingresoProveedor?.nombreComercial}.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDialog = false
                    viewModel.confirmarIngreso(session?.nombre ?: "Bodega")
                }) { Text("Confirmar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarDialog = false }) { Text("Cancelar") } }
        )
    }

    ingresoDetalle?.let { ing ->
        val dets = viewModel.parseDetallesIngreso(ing)
        AlertDialog(
            onDismissRequest = { ingresoDetalle = null },
            title = { Text("Ingreso ${ing.numeroReferencia}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Proveedor: ${ing.proveedorNombre}", fontWeight = FontWeight.SemiBold)
                    HorizontalDivider()
                    dets.forEach { d ->
                        Text("• ${d.productoNombre} +${d.cantidad} (${clp.format(d.subtotal)})", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text("Total: ${clp.format(ing.costoTotal)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton(onClick = { ingresoDetalle = null }) { Text("Cerrar") } }
        )
    }
}
