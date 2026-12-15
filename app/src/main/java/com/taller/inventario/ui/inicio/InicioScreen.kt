package com.taller.inventario.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.ui.navigation.Screen
import com.taller.inventario.ui.operaciones.OperacionesViewModel
import com.taller.inventario.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun InicioScreen(
    operacionesViewModel: OperacionesViewModel,
    session: UsuarioSession?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by operacionesViewModel.uiState.collectAsState()
    val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply { maximumFractionDigits = 0 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bienvenida
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hola, ${session?.nombre ?: "Operario"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Rol: ${session?.rol?.etiqueta ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    if (state.pendientesSyncCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.pendientesSyncCount} operación(es) pendientes de sincronización",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StockLowOnContainer
                        )
                    }
                }
                IconButton(onClick = { operacionesViewModel.sincronizarTodo() }, enabled = !state.isSyncing) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = "Sincronizar", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // KPIs principales
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard(
                title = "Productos",
                value = state.totalProductos.toString(),
                icon = Icons.Default.Inventory2,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Stock Total",
                value = state.stockTotal.toString(),
                icon = Icons.Default.Layers,
                containerColor = StockNormalContainer,
                contentColor = StockNormalOnContainer,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard(
                title = "Bajo Stock",
                value = state.productosBajoStock.size.toString(),
                icon = Icons.Default.WarningAmber,
                containerColor = StockLowContainer,
                contentColor = StockLowOnContainer,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Agotados",
                value = state.productosAgotados.size.toString(),
                icon = Icons.Default.ErrorOutline,
                containerColor = StockEmptyContainer,
                contentColor = StockEmptyOnContainer,
                modifier = Modifier.weight(1f)
            )
        }

        // Accesos rápidos según rol
        Text("Accesos Rápidos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        val esCliente = session?.rol == RolUsuario.CLIENTE
        val accesos = buildList {
            if (session?.tienePermiso(Permisos.PRODUCTOS_VER) == true) add(Triple("Productos", Icons.Default.Inventory, Screen.ListaProductos.route))
            if (session?.tienePermiso(Permisos.VENTAS_CREAR) == true) add(Triple(if (esCliente) "Comprar" else "Ventas", Icons.Default.PointOfSale, Screen.Ventas.route))
            if (session?.tienePermiso(Permisos.INGRESOS_CREAR) == true) add(Triple("Ingresos", Icons.Default.AddShoppingCart, Screen.Ingresos.route))
            if (session?.tienePermiso(Permisos.CONSUMOS_CREAR) == true) add(Triple("Consumo", Icons.Default.Handyman, Screen.Consumos.route))
            if (session?.tienePermiso(Permisos.DEVOLUCIONES_CREAR) == true) add(Triple("Devoluciones", Icons.Default.AssignmentReturn, Screen.Devoluciones.route))
            if (session?.tienePermiso(Permisos.UBICACIONES_VER) == true) add(Triple("Bodega", Icons.Default.Place, Screen.Bodega.route))
            if (session?.tienePermiso(Permisos.REPOSICION_VER) == true) add(Triple("Reposición", Icons.Default.LocalShipping, Screen.Reposicion.route))
            if (session?.tienePermiso(Permisos.MOVIMIENTOS_VER) == true) add(Triple("Movimientos", Icons.Default.SwapHoriz, Screen.Movimientos.route))
            add(Triple("Consulta VIN", Icons.Default.DirectionsCar, Screen.VinConsulta.route))
        }

        accesos.chunked(3).forEach { fila ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { (titulo, icono, ruta) ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.weight(1f).clickable { onNavigate(ruta) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icono, contentDescription = titulo, tint = MaterialTheme.colorScheme.primary)
                            Text(titulo, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // Últimas Ventas / Compras del Cliente
        if (session?.tieneAlgunPermiso(Permisos.VENTAS_VER, Permisos.VENTAS_VER_PROPIAS) == true) {
            val ventasMostrar = if (esCliente) {
                state.ventas.filter { it.vendedorCorreo.equals(session?.correo, ignoreCase = true) }
            } else state.ventas
            DashboardSectionCard(if (esCliente) "Mis Últimas Compras" else "Últimas Ventas") {
                if (ventasMostrar.isEmpty()) {
                    Text(if (esCliente) "Aún no realizas compras" else "Sin ventas registradas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ventasMostrar.take(3).forEach { v ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${v.numeroBoleta} • ${v.clienteNombre}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(clp.format(v.total), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Últimos Ingresos
        if (session?.tienePermiso(Permisos.INGRESOS_VER) == true) {
            DashboardSectionCard("Últimos Ingresos / Compras") {
                if (state.ingresos.isEmpty()) {
                    Text("Sin ingresos registrados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.ingresos.take(3).forEach { ing ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ing.numeroReferencia} • ${ing.proveedorNombre}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(clp.format(ing.costoTotal), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Movimientos Recientes
        if (session?.tienePermiso(Permisos.MOVIMIENTOS_VER) == true) {
            DashboardSectionCard("Movimientos Recientes") {
                if (state.movimientos.isEmpty()) {
                    Text("Sin movimientos registrados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.movimientos.take(5).forEach { mov ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${mov.tipo.replace("_", " ")} • ${mov.productoCodigo}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text("${mov.cantidad} un. (${mov.stockAnterior}->${mov.stockNuevo})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(28.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = contentColor)
                Text(title, style = MaterialTheme.typography.labelSmall, color = contentColor)
            }
        }
    }
}

@Composable
private fun DashboardSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            content()
        }
    }
}
