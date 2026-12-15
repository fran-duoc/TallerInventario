package com.taller.inventario.ui.operaciones

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taller.inventario.ui.theme.*
import com.taller.inventario.util.EmailHelper
import java.text.NumberFormat
import java.util.Locale

private val TIPOS_MOVIMIENTO = listOf(
    null to "Todos",
    "INGRESO_POR_COMPRA" to "Ingreso Compra",
    "SALIDA_POR_VENTA" to "Salida Venta",
    "SALIDA_POR_CONSUMO_INTERNO" to "Consumo Interno",
    "INGRESO_POR_DEVOLUCION" to "Devolución",
    "AJUSTE_DE_INVENTARIO" to "Ajuste"
)

@Composable
fun MovimientosScreen(
    viewModel: OperacionesViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    val filtrados = remember(state.movimientos, state.filtroTipoMovimiento, state.busquedaMovimiento) {
        val q = state.busquedaMovimiento.trim().lowercase()
        state.movimientos.filter { mov ->
            val okTipo = state.filtroTipoMovimiento == null || mov.tipo == state.filtroTipoMovimiento
            val okQuery = q.isBlank() ||
                    mov.productoCodigo.lowercase().contains(q) ||
                    mov.productoNombre.lowercase().contains(q) ||
                    mov.referencia.lowercase().contains(q) ||
                    mov.usuarioResponsable.lowercase().contains(q)
            okTipo && okQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.busquedaMovimiento,
            onValueChange = viewModel::setBusquedaMovimiento,
            label = { Text("Buscar por producto, referencia o responsable") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TIPOS_MOVIMIENTO.forEach { (tipo, etiqueta) ->
                FilterChip(
                    selected = state.filtroTipoMovimiento == tipo,
                    onClick = { viewModel.setFiltroTipoMovimiento(tipo) },
                    label = { Text(etiqueta) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (filtrados.isEmpty()) {
                item { Text("No hay movimientos registrados con los filtros seleccionados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(filtrados, key = { "${it.id}-${it.operationId}" }) { mov ->
                    val esIngreso = mov.tipo.startsWith("INGRESO")
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = if (esIngreso) StockNormalContainer else StockLowContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = mov.tipo.replace("_", " "),
                                        color = if (esIngreso) StockNormalOnContainer else StockLowOnContainer,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "Stock: ${mov.stockAnterior} -> ${mov.stockNuevo}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("${mov.productoCodigo} • ${mov.productoNombre}", fontWeight = FontWeight.Bold)
                            Text("Cantidad: ${mov.cantidad} | Ref: ${mov.referencia.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                            if (mov.observaciones.isNotBlank()) {
                                Text("Obs: ${mov.observaciones}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Resp: ${mov.usuarioResponsable}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(mov.fecha.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReposicionScreen(
    viewModel: OperacionesViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply { maximumFractionDigits = 0 }
    val snackbarHostState = remember { SnackbarHostState() }
    var mensajeInfo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.productos) {
        viewModel.cargarReposicion()
    }

    LaunchedEffect(mensajeInfo) {
        mensajeInfo?.let {
            snackbarHostState.showSnackbar(it)
            mensajeInfo = null
        }
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Column {
                            Text("Reposición de Inventario", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                "Productos bajo mínimo o agotados agrupados por proveedor. Genera el borrador de solicitud para revisión manual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (state.reposicionGrupos.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = StockNormalContainer)) {
                        Text(
                            "¡Todo el inventario se encuentra sobre su stock mínimo!",
                            color = StockNormalOnContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.reposicionGrupos, key = { "${it.proveedorCodigo}-${it.proveedorNombre}" }) { grupo ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(grupo.proveedorNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = grupo.proveedorCorreo?.takeIf { it.isNotBlank() } ?: "Sin correo registrado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!grupo.proveedorTelefono.isNullOrBlank()) {
                                    IconButton(onClick = {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${grupo.proveedorTelefono}")))
                                        } catch (_: Exception) {}
                                    }) {
                                        Icon(Icons.Default.Phone, contentDescription = "Llamar proveedor", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                            HorizontalDivider()
                            grupo.productos.forEach { prod ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${prod.codigo} • ${prod.nombre}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("Actual: ${prod.cantidadActual} | Mín: ${prod.stockMinimo} | Costo: ${clp.format(prod.precioCompra)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Surface(color = StockLowContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "Pedir ${prod.cantidadSugerida}",
                                            color = StockLowOnContainer,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val ok = EmailHelper.abrirBorradorCorreo(context, grupo)
                                    if (!ok) mensajeInfo = "No se encontró una aplicación de correo instalada"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Abrir Borrador de Correo", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
