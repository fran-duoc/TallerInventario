package com.taller.inventario.ui.catalogos

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.taller.inventario.data.local.ClienteEntity
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.local.ProveedorEntity
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.UsuarioSession
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProveedoresScreen(
    viewModel: CatalogosViewModel,
    session: UsuarioSession?,
    onFiltrarProductosProveedor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val puedeGestionar = session?.tienePermiso(Permisos.PROVEEDORES_GESTIONAR) == true
    var dialogProveedor by remember { mutableStateOf<Pair<ProveedorEntity?, Boolean>?>(null) } // entity, esEdicion
    var provDetalle by remember { mutableStateOf<ProveedorEntity?>(null) }
    var asociarDialogProv by remember { mutableStateOf<ProveedorEntity?>(null) }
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (puedeGestionar) {
                FloatingActionButton(
                    onClick = { dialogProveedor = null to false },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo proveedor")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            items(state.proveedores, key = { it.codigo }) { prov ->
                val asociados = state.productos.filter {
                    it.proveedorCodigo.equals(prov.codigo, true) || it.proveedorNombre.equals(prov.nombreComercial, true)
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().clickable { provDetalle = prov }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${prov.codigo} • ${prov.nombreComercial}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(prov.correo, style = MaterialTheme.typography.bodySmall)
                            }
                            AssistChip(onClick = {}, label = { Text(if (prov.activo) "Activo" else "Inactivo") })
                        }
                        if (prov.categoriasAsociadas.isNotBlank()) {
                            Text("Categorías: ${prov.categoriasAsociadas}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${asociados.size} producto(s) asociados", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (prov.telefono.isNotBlank()) {
                                IconButton(onClick = {
                                    try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${prov.telefono}"))) } catch (_: Exception) {}
                                }) {
                                    Icon(Icons.Default.Phone, contentDescription = "Llamar", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            TextButton(onClick = { onFiltrarProductosProveedor(prov.nombreComercial) }) {
                                Text("Ver Productos")
                            }
                            if (puedeGestionar) {
                                TextButton(onClick = { asociarDialogProv = prov }) { Text("Asociar") }
                                IconButton(onClick = { dialogProveedor = prov to true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    dialogProveedor?.let { (prov, esEdicion) ->
        var codigo by remember { mutableStateOf(prov?.codigo ?: "") }
        var nombre by remember { mutableStateOf(prov?.nombreComercial ?: "") }
        var correo by remember { mutableStateOf(prov?.correo ?: "") }
        var telefono by remember { mutableStateOf(prov?.telefono ?: "") }
        var categorias by remember { mutableStateOf(prov?.categoriasAsociadas ?: "") }
        var activo by remember { mutableStateOf(prov?.activo ?: true) }

        AlertDialog(
            onDismissRequest = { dialogProveedor = null },
            title = { Text(if (esEdicion) "Editar Proveedor" else "Nuevo Proveedor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = codigo, onValueChange = { codigo = it.uppercase() }, enabled = !esEdicion, label = { Text("Código *") }, singleLine = true)
                    OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre comercial *") }, singleLine = true)
                    OutlinedTextField(value = correo, onValueChange = { correo = it }, label = { Text("Correo electrónico *") }, singleLine = true)
                    OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono (opcional)") }, singleLine = true)
                    OutlinedTextField(value = categorias, onValueChange = { categorias = it }, label = { Text("Categorías asociadas") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = activo, onCheckedChange = { activo = it })
                        Text("Proveedor activo")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.guardarProveedor(codigo, nombre, correo, telefono, categorias, activo, esEdicion) {
                        dialogProveedor = null
                    }
                }) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { dialogProveedor = null }) { Text("Cancelar") } }
        )
    }

    provDetalle?.let { prov ->
        val prods = state.productos.filter {
            it.proveedorCodigo.equals(prov.codigo, true) || it.proveedorNombre.equals(prov.nombreComercial, true)
        }
        AlertDialog(
            onDismissRequest = { provDetalle = null },
            title = { Text(prov.nombreComercial) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Código: ${prov.codigo}")
                    Text("Correo: ${prov.correo}")
                    Text("Teléfono: ${prov.telefono.ifBlank { "-" }}")
                    HorizontalDivider()
                    Text("Productos asociados (${prods.size}):", fontWeight = FontWeight.Bold)
                    prods.forEach { p -> Text("• ${p.codigo} - ${p.nombre} (Stock: ${p.cantidad})", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { provDetalle = null }) { Text("Cerrar") } }
        )
    }

    asociarDialogProv?.let { prov ->
        AlertDialog(
            onDismissRequest = { asociarDialogProv = null },
            title = { Text("Asociar producto a ${prov.nombreComercial}") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(state.productos) { prod ->
                        TextButton(
                            onClick = {
                                viewModel.asociarProductoAProveedor(prov.codigo, prod.codigo)
                                asociarDialogProv = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${prod.codigo} • ${prod.nombre}", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { asociarDialogProv = null }) { Text("Cerrar") } }
        )
    }
}

@Composable
fun ClientesScreen(
    viewModel: CatalogosViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val puedeGestionar = session?.tienePermiso(Permisos.CLIENTES_GESTIONAR) == true
    var dialogCliente by remember { mutableStateOf<Pair<ClienteEntity?, Boolean>?>(null) }
    var clienteHistorial by remember { mutableStateOf<ClienteEntity?>(null) }
    val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply { maximumFractionDigits = 0 }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    val filtrados = remember(state.clientes, state.busquedaCliente) {
        val q = state.busquedaCliente.trim().lowercase()
        state.clientes.filter {
            q.isBlank() || it.nombre.lowercase().contains(q) || it.rutODni.lowercase().contains(q) || it.correo.lowercase().contains(q)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (puedeGestionar) {
                FloatingActionButton(
                    onClick = { dialogCliente = null to false },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Nuevo cliente")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.busquedaCliente,
                onValueChange = viewModel::onBusquedaClienteChange,
                label = { Text("Buscar cliente por nombre, RUT o correo") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtrados, key = { "${it.id}-${it.nombre}" }) { cli ->
                    val ventasRel = viewModel.ventasDeCliente(cli)
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cli.nombre, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("RUT/DNI: ${cli.rutODni.ifBlank { "-" }} • ${cli.telefono.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                    if (cli.correo.isNotBlank()) Text(cli.correo, style = MaterialTheme.typography.labelSmall)
                                }
                                if (puedeGestionar) {
                                    IconButton(onClick = { dialogCliente = cli to true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar cliente")
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${ventasRel.size} venta(s) asociadas", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = { clienteHistorial = cli }) { Text("Ver Ventas") }
                            }
                        }
                    }
                }
            }
        }
    }

    dialogCliente?.let { (cli, esEdicion) ->
        var rut by remember { mutableStateOf(cli?.rutODni ?: "") }
        var nombre by remember { mutableStateOf(cli?.nombre ?: "") }
        var correo by remember { mutableStateOf(cli?.correo ?: "") }
        var telefono by remember { mutableStateOf(cli?.telefono ?: "") }
        var direccion by remember { mutableStateOf(cli?.direccion ?: "") }

        AlertDialog(
            onDismissRequest = { dialogCliente = null },
            title = { Text(if (esEdicion) "Editar Cliente" else "Nuevo Cliente") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre completo *") }, singleLine = true)
                    OutlinedTextField(value = rut, onValueChange = { rut = it }, label = { Text("RUT / DNI") }, singleLine = true)
                    OutlinedTextField(value = correo, onValueChange = { correo = it }, label = { Text("Correo") }, singleLine = true)
                    OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true)
                    OutlinedTextField(value = direccion, onValueChange = { direccion = it }, label = { Text("Dirección") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.guardarCliente(cli, rut, nombre, correo, telefono, direccion) { dialogCliente = null }
                }) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { dialogCliente = null }) { Text("Cancelar") } }
        )
    }

    clienteHistorial?.let { cli ->
        val ventas = viewModel.ventasDeCliente(cli)
        AlertDialog(
            onDismissRequest = { clienteHistorial = null },
            title = { Text("Ventas de ${cli.nombre}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (ventas.isEmpty()) Text("Sin ventas registradas para este cliente.")
                    else ventas.forEach { v ->
                        Text("• ${v.numeroBoleta}: ${clp.format(v.total)} (${v.estado})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { clienteHistorial = null }) { Text("Cerrar") } }
        )
    }
}

@Composable
fun BodegaScreen(
    viewModel: CatalogosViewModel,
    session: UsuarioSession?,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val puedeEditar = session?.tienePermiso(Permisos.UBICACIONES_GESTIONAR) == true
    var prodAReubicar by remember { mutableStateOf<ProductoEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensajes()
        }
    }

    val filtrados = remember(state.productos, state.busquedaBodega) {
        val q = state.busquedaBodega.trim().lowercase()
        state.productos.filter {
            q.isBlank() ||
                    it.nombre.lowercase().contains(q) ||
                    it.codigo.lowercase().contains(q) ||
                    it.ubicacionZona.lowercase().contains(q) ||
                    it.ubicacionEstante.lowercase().contains(q) ||
                    it.ubicacionRepisa.lowercase().contains(q)
        }
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.busquedaBodega,
                onValueChange = viewModel::onBusquedaBodegaChange,
                label = { Text("Buscar por producto, zona, estante o repisa") },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtrados, key = { it.codigo }) { prod ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${prod.codigo} • ${prod.nombre}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("Stock disponible: ${prod.cantidad} ${prod.unidadMedida}", style = MaterialTheme.typography.labelSmall)
                                }
                                if (puedeEditar) {
                                    TextButton(onClick = { prodAReubicar = prod }) {
                                        Icon(Icons.Default.EditLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reubicar")
                                    }
                                }
                            }
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Zona: ${prod.ubicacionZona}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("Estante: ${prod.ubicacionEstante}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("Repisa: ${prod.ubicacionRepisa}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    prodAReubicar?.let { prod ->
        var zona by remember { mutableStateOf(prod.ubicacionZona) }
        var estante by remember { mutableStateOf(prod.ubicacionEstante) }
        var repisa by remember { mutableStateOf(prod.ubicacionRepisa) }
        var obs by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { prodAReubicar = null },
            title = { Text("Reubicar ${prod.codigo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(prod.nombre, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = zona, onValueChange = { zona = it }, label = { Text("Zona *") }, singleLine = true)
                    OutlinedTextField(value = estante, onValueChange = { estante = it }, label = { Text("Estante *") }, singleLine = true)
                    OutlinedTextField(value = repisa, onValueChange = { repisa = it }, label = { Text("Repisa / Nivel *") }, singleLine = true)
                    OutlinedTextField(value = obs, onValueChange = { obs = it }, label = { Text("Motivo / Observación") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reubicarProducto(prod.codigo, zona, estante, repisa, obs, session?.nombre ?: "Bodega") {
                        prodAReubicar = null
                    }
                }) { Text("Guardar Ubicación", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { prodAReubicar = null }) { Text("Cancelar") } }
        )
    }
}
