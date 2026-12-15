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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.local.VentaEntity
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.util.NotificationHelper
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VentasScreen(
    viewModel: OperacionesViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val esCliente = session?.rol == RolUsuario.CLIENTE
    val puedeCrear = session?.tienePermiso(Permisos.VENTAS_CREAR) == true
    val ventasVisibles = remember(state.ventas, esCliente, session) {
        if (esCliente && session != null) {
            state.ventas.filter { it.vendedorCorreo.equals(session.correo, ignoreCase = true) }
        } else {
            state.ventas
        }
    }
    var tabIndex by remember { mutableIntStateOf(if (puedeCrear) 0 else 1) }
    var busquedaProd by remember { mutableStateOf("") }
    var productoElegido by remember { mutableStateOf<ProductoEntity?>(null) }
    var cantidadText by remember { mutableStateOf("1") }
    var confirmarDialog by remember { mutableStateOf(false) }
    var ventaDetalle by remember { mutableStateOf<VentaEntity?>(null) }
    var expCliente by remember { mutableStateOf(false) }

    val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply { maximumFractionDigits = 0 }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (puedeCrear) {
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text(if (esCliente) "Comprar Repuestos" else "Nueva Venta") }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text(if (esCliente) "Mis Compras (${ventasVisibles.size})" else "Historial (${ventasVisibles.size})") }
                    )
                }
            }

            if (tabIndex == 0 && puedeCrear) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Selección cliente o comprador
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (esCliente && session != null) {
                                LaunchedEffect(session.nombre) {
                                    viewModel.setVentaEsMostrador(true)
                                    viewModel.setVentaMostradorNombre(session.nombre)
                                }
                                Text("Comprador", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${session.nombre} (${session.correo})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            } else {
                                Text("Cliente", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = state.ventaEsMostrador,
                                        onCheckedChange = viewModel::setVentaEsMostrador
                                    )
                                    Text("Venta rápida / Mostrador (sin cuenta obligatoria)", style = MaterialTheme.typography.bodySmall)
                                }
                                if (state.ventaEsMostrador) {
                                    OutlinedTextField(
                                        value = state.ventaClienteMostradorNombre,
                                        onValueChange = viewModel::setVentaMostradorNombre,
                                        label = { Text("Nombre referencia (opcional)") },
                                        placeholder = { Text("Cliente Mostrador") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    ExposedDropdownMenuBox(expanded = expCliente, onExpandedChange = { expCliente = !expCliente }) {
                                        OutlinedTextField(
                                            value = state.ventaClienteSeleccionado?.nombre ?: "Seleccionar cliente...",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Cliente registrado *") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expCliente) },
                                            modifier = Modifier.menuAnchor().fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(expanded = expCliente, onDismissRequest = { expCliente = false }) {
                                            state.clientes.forEach { cli ->
                                                DropdownMenuItem(
                                                    text = { Text("${cli.nombre} (${cli.rutODni})") },
                                                    onClick = { viewModel.setVentaClienteSeleccionado(cli); expCliente = false }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Buscar y agregar productos
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Agregar Repuestos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = busquedaProd,
                                onValueChange = { busquedaProd = it },
                                label = { Text("Buscar producto por código o nombre") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filtrados = state.productos.filter {
                                busquedaProd.isBlank() ||
                                        it.nombre.contains(busquedaProd, ignoreCase = true) ||
                                        it.codigo.contains(busquedaProd, ignoreCase = true)
                            }.take(6)
                            filtrados.forEach { prod ->
                                val selected = productoElegido?.codigo == prod.codigo
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { productoElegido = prod }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${prod.codigo} • ${prod.nombre}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            Text("Stock: ${prod.cantidad} | ${clp.format(prod.precioVenta)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = cantidadText,
                                    onValueChange = { cantidadText = it.filter(Char::isDigit) },
                                    label = { Text("Cantidad *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val cant = cantidadText.toIntOrNull() ?: 0
                                        productoElegido?.let { viewModel.agregarProductoAVenta(it, cant) }
                                    },
                                    enabled = productoElegido != null
                                ) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Agregar")
                                }
                            }
                        }
                    }

                    // Carrito / Resumen
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Detalle de Venta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            if (state.carritoVenta.isEmpty()) {
                                Text("No hay productos agregados aún.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                state.carritoVenta.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.producto.nombre, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            Text("${item.cantidad} x ${clp.format(item.producto.precioVenta)} = ${clp.format(item.subtotal)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = { viewModel.quitarProductoDeVenta(item.producto.codigo) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                HorizontalDivider()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text(clp.format(state.totalCarritoVenta), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            OutlinedTextField(
                                value = state.ventaObservaciones,
                                onValueChange = viewModel::setVentaObservaciones,
                                label = { Text("Observaciones (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { confirmarDialog = true },
                                enabled = state.carritoVenta.isNotEmpty() && !state.isLoading,
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                                else Text(if (esCliente) "Revisar y Confirmar Compra" else "Revisar y Confirmar Venta", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (ventasVisibles.isEmpty()) {
                        item { Text(if (esCliente) "Aún no has realizado compras" else "No hay ventas registradas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(ventasVisibles, key = { it.operationId }) { venta ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth().clickable { ventaDetalle = venta }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(venta.numeroBoleta, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(clp.format(venta.total), fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("Cliente: ${venta.clienteNombre} • Vendedor: ${venta.vendedorNombre}", style = MaterialTheme.typography.bodySmall)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Estado: ${venta.estado}", style = MaterialTheme.typography.labelSmall)
                                        if (venta.syncStatus == "PENDIENTE_SYNC") {
                                            Text("Pendiente Sync", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        }
                                    }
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
            title = { Text(if (esCliente) "Confirmar Compra" else "Confirmar Venta") },
            text = {
                Text(
                    if (esCliente) {
                        "Confirmas la compra de ${state.carritoVenta.sumOf { it.cantidad }} unidad(es) por un total de ${clp.format(state.totalCarritoVenta)}?"
                    } else {
                        "Se venderán ${state.carritoVenta.sumOf { it.cantidad }} unidades por un total de ${clp.format(state.totalCarritoVenta)}. El stock se descontará automáticamente."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDialog = false
                    val itemsVendidos = state.carritoVenta.toList()
                    viewModel.confirmarVenta(
                        vendedorCorreo = session?.correo ?: "vendedor@taller.cl",
                        vendedorNombre = session?.nombre ?: "Vendedor"
                    ) {
                        itemsVendidos.forEach { item ->
                            val restante = item.producto.cantidad - item.cantidad
                            if (restante <= item.producto.stockMinimo) {
                                NotificationHelper.emitirAlertaStock(
                                    context,
                                    item.producto.nombre,
                                    item.producto.codigo,
                                    restante,
                                    maxOf(0, item.producto.stockMinimo * 2 - restante)
                                )
                            }
                        }
                        tabIndex = 1
                    }
                }) { Text("Confirmar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarDialog = false }) { Text("Cancelar") } }
        )
    }

    ventaDetalle?.let { v ->
        val detalles = viewModel.parseDetallesVenta(v)
        AlertDialog(
            onDismissRequest = { ventaDetalle = null },
            title = { Text("Detalle ${v.numeroBoleta}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cliente: ${v.clienteNombre}", fontWeight = FontWeight.SemiBold)
                    Text("Estado: ${v.estado}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    detalles.forEach { d ->
                        Text("• ${d.productoNombre} x${d.cantidad} (${clp.format(d.subtotal)}) - Dev: ${d.cantidadDevuelta}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text("Total: ${clp.format(v.total)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton(onClick = { ventaDetalle = null }) { Text("Cerrar") } }
        )
    }
}
