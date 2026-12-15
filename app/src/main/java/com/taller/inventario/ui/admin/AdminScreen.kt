package com.taller.inventario.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.remote.dto.ConfiguracionSistemaDto
import com.taller.inventario.data.remote.dto.UsuarioDto
import com.taller.inventario.ui.auth.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val state by authViewModel.uiState.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }
    var mostrarDialogoNuevoUsuario by remember { mutableStateOf(false) }
    var usuarioEditando by remember { mutableStateOf<UsuarioDto?>(null) }
    var configEditando by remember { mutableStateOf<ConfiguracionSistemaDto?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        authViewModel.cargarDatosAdmin()
    }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        val msg = state.successMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            authViewModel.limpiarMensajes()
        }
    }

    if (state.session?.tienePermiso(Permisos.ADMIN_USUARIOS) != true) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Acceso restringido al rol Administrador", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (tabIndex == 0) {
                FloatingActionButton(
                    onClick = { mostrarDialogoNuevoUsuario = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Nuevo usuario")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Usuarios y Roles") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Configuración") })
            }

            if (state.adminLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (tabIndex == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.adminUsuarios, key = { it.id }) { usuario ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(usuario.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text(usuario.correo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = usuario.activo,
                                        onCheckedChange = { authViewModel.cambiarEstadoUsuario(usuario.id, it) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssistChip(onClick = {}, label = { Text(usuario.rol) })
                                    TextButton(onClick = { usuarioEditando = usuario }) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rol y Permisos")
                                    }
                                }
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
                    items(state.adminConfiguraciones, key = { it.clave }) { cfg ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cfg.clave, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("Valor: ${cfg.valor}", style = MaterialTheme.typography.bodyMedium)
                                    cfg.descripcion?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { configEditando = cfg }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar configuración")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoNuevoUsuario) {
        NuevoUsuarioAdminDialog(
            onDismiss = { mostrarDialogoNuevoUsuario = false },
            onConfirm = { correo, nombre, telefono, pass, rol ->
                mostrarDialogoNuevoUsuario = false
                authViewModel.crearUsuarioAdmin(correo, nombre, telefono, pass, rol)
            }
        )
    }

    usuarioEditando?.let { user ->
        EditarRolPermisosDialog(
            usuario = user,
            permisosCatalogo = state.adminPermisosCatalogo.ifEmpty { Permisos.defaultsForRol(RolUsuario.ADMINISTRADOR).toList().sorted() },
            onDismiss = { usuarioEditando = null },
            onConfirm = { nuevoRol, nuevosPermisos ->
                usuarioEditando = null
                authViewModel.actualizarRolYPermisos(user.id, nuevoRol, nuevosPermisos)
            }
        )
    }

    configEditando?.let { cfg ->
        var valor by remember { mutableStateOf(cfg.valor) }
        AlertDialog(
            onDismissRequest = { configEditando = null },
            title = { Text("Editar ${cfg.clave}") },
            text = {
                OutlinedTextField(
                    value = valor,
                    onValueChange = { valor = it },
                    label = { Text("Valor *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (valor.isNotBlank()) {
                            authViewModel.actualizarConfiguracion(cfg.clave, valor, cfg.descripcion)
                            configEditando = null
                        }
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { configEditando = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuevoUsuarioAdminDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf(RolUsuario.VENDEDOR.name) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear Usuario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre *") }, singleLine = true)
                OutlinedTextField(value = correo, onValueChange = { correo = it }, label = { Text("Correo *") }, singleLine = true)
                OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña (mín. 6) *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = rol,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rol *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        RolUsuario.entries.forEach { r ->
                            DropdownMenuItem(text = { Text(r.name) }, onClick = { rol = r.name; expanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nombre.isBlank() || AuthViewModel.validarCorreo(correo) != null || password.length < 6) {
                    error = "Completa nombre, correo válido y contraseña (mín. 6 caracteres)"
                } else {
                    onConfirm(correo, nombre, telefono, password, rol)
                }
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditarRolPermisosDialog(
    usuario: UsuarioDto,
    permisosCatalogo: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, Set<String>) -> Unit
) {
    var rolSeleccionado by remember { mutableStateOf(usuario.rol) }
    var permisosSeleccionados by remember { mutableStateOf(usuario.permisos.toMutableSet()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permisos de ${usuario.nombre}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = rolSeleccionado,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rol") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        RolUsuario.entries.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.name) },
                                onClick = {
                                    rolSeleccionado = r.name
                                    permisosSeleccionados = Permisos.defaultsForRol(r).toMutableSet()
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Permisos activos:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                permisosCatalogo.forEach { perm ->
                    val checked = permisosSeleccionados.contains(perm)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                permisosSeleccionados = permisosSeleccionados.toMutableSet().apply {
                                    if (isChecked) add(perm) else remove(perm)
                                }
                            }
                        )
                        Text(perm, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(rolSeleccionado, permisosSeleccionados) }) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
