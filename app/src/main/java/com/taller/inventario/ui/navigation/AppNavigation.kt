package com.taller.inventario.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.ui.admin.AdminScreen
import com.taller.inventario.ui.auth.AuthViewModel
import com.taller.inventario.ui.auth.LoginScreen
import com.taller.inventario.ui.auth.RecuperarPasswordScreen
import com.taller.inventario.ui.auth.RegistroScreen
import com.taller.inventario.ui.catalogos.BodegaScreen
import com.taller.inventario.ui.catalogos.CatalogosViewModel
import com.taller.inventario.ui.catalogos.ClientesScreen
import com.taller.inventario.ui.catalogos.ProveedoresScreen
import com.taller.inventario.ui.consulta.VinConsultaScreen
import com.taller.inventario.ui.inicio.InicioScreen
import com.taller.inventario.ui.operaciones.*
import com.taller.inventario.ui.perfil.PerfilScreen
import com.taller.inventario.ui.producto.ListaProductosScreen
import com.taller.inventario.ui.producto.ProductoFormScreen
import com.taller.inventario.ui.producto.ProductoViewModel
import com.taller.inventario.util.NotificationHelper
import kotlinx.coroutines.launch

private data class NavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TallerAppRoot(
    authViewModel: AuthViewModel,
    productoViewModel: ProductoViewModel,
    operacionesViewModel: OperacionesViewModel,
    catalogosViewModel: CatalogosViewModel
) {
    val authState by authViewModel.uiState.collectAsState()

    if (!authState.initialized) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val session = authState.session
    if (session == null) {
        val authNav = rememberNavController()
        NavHost(navController = authNav, startDestination = Screen.Login.route) {
            composable(Screen.Login.route) {
                LoginScreen(
                    viewModel = authViewModel,
                    onNavigateToRegistro = { authNav.navigate(Screen.Registro.route) },
                    onNavigateToRecuperar = { authNav.navigate(Screen.RecuperarPassword.route) }
                )
            }
            composable(Screen.Registro.route) {
                RegistroScreen(
                    viewModel = authViewModel,
                    onNavigateBack = { authNav.popBackStack() }
                )
            }
            composable(Screen.RecuperarPassword.route) {
                RecuperarPasswordScreen(
                    viewModel = authViewModel,
                    onNavigateBack = { authNav.popBackStack() }
                )
            }
        }
    } else {
        LaunchedEffect(session.usuarioId, session.token) {
            if (!session.isOfflineSession) {
                operacionesViewModel.refrescarInicial()
            }
        }
        AuthenticatedMainShell(
            session = session,
            authViewModel = authViewModel,
            productoViewModel = productoViewModel,
            operacionesViewModel = operacionesViewModel,
            catalogosViewModel = catalogosViewModel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMainShell(
    session: UsuarioSession,
    authViewModel: AuthViewModel,
    productoViewModel: ProductoViewModel,
    operacionesViewModel: OperacionesViewModel,
    catalogosViewModel: CatalogosViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val opState by operacionesViewModel.uiState.collectAsState()
    val prodState by productoViewModel.uiState.collectAsState()

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Screen.Inicio.route

    val drawerItems = remember(session) { buildDrawerItems(session) }
    val bottomItems = remember(drawerItems) { buildBottomItems(drawerItems) }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Screen.Inicio.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val tituloActual = remember(currentRoute, drawerItems) {
        when {
            currentRoute.startsWith("producto_form") -> "Formulario de Producto"
            currentRoute == Screen.VinConsulta.route -> Screen.VinConsulta.titulo
            else -> drawerItems.firstOrNull { it.screen.route == currentRoute }?.label ?: "Taller Puente Alto"
        }
    }

    val isFullScreenSubRoute = currentRoute.startsWith("producto_form") || currentRoute == Screen.VinConsulta.route

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isFullScreenSubRoute,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(18.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(session.nombre, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(session.correo, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f), shape = MaterialTheme.shapes.small) {
                        Text(
                            text = session.rol.etiqueta + if (session.isOfflineSession) " • Modo Offline" else "",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    drawerItems.forEach { item ->
                        NavigationDrawerItem(
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                            selected = currentRoute == item.screen.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateToTopLevel(item.screen.route)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                        label = { Text("Consulta VIN (NHTSA)") },
                        selected = currentRoute == Screen.VinConsulta.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Screen.VinConsulta.route)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                if (!isFullScreenSubRoute) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(tituloActual, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                if (opState.pendientesSyncCount > 0) {
                                    Text(
                                        text = "${opState.pendientesSyncCount} pendiente(s) por sincronizar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Abrir menú", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        },
                        actions = {
                            IconButton(onClick = { navController.navigate(Screen.VinConsulta.route) }) {
                                Icon(Icons.Default.DirectionsCar, contentDescription = "Consulta VIN", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                            IconButton(
                                onClick = { operacionesViewModel.sincronizarTodo() },
                                enabled = !opState.isSyncing
                            ) {
                                if (opState.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Sync, contentDescription = "Sincronizar", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            IconButton(onClick = {
                                val critico = prodState.productos.firstOrNull { it.cantidad <= it.stockMinimo }
                                    ?: prodState.productos.firstOrNull()
                                if (critico != null) {
                                    NotificationHelper.emitirAlertaStock(
                                        context, critico.nombre, critico.codigo, critico.cantidad, critico.cantidadSugeridaReposicion
                                    )
                                }
                            }) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = "Alerta de stock", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
                    )
                }
            },
            bottomBar = {
                if (!isFullScreenSubRoute && bottomItems.isNotEmpty()) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        bottomItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.screen.route,
                                onClick = { navigateToTopLevel(item.screen.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavigationHost(
                navController = navController,
                session = session,
                authViewModel = authViewModel,
                productoViewModel = productoViewModel,
                operacionesViewModel = operacionesViewModel,
                catalogosViewModel = catalogosViewModel,
                onNavigateTopLevel = navigateToTopLevel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun AppNavigationHost(
    navController: NavHostController,
    session: UsuarioSession,
    authViewModel: AuthViewModel,
    productoViewModel: ProductoViewModel,
    operacionesViewModel: OperacionesViewModel,
    catalogosViewModel: CatalogosViewModel,
    onNavigateTopLevel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Inicio.route,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(initialOffsetX = { it / 3 }, animationSpec = tween(260)) + fadeIn(animationSpec = tween(260))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideInHorizontally(initialOffsetX = { -it / 3 }, animationSpec = tween(260)) + fadeIn(animationSpec = tween(260))
        },
        popExitTransition = {
            slideOutHorizontally(targetOffsetX = { it / 3 }, animationSpec = tween(260)) + fadeOut(animationSpec = tween(260))
        }
    ) {
        composable(Screen.Inicio.route) {
            InicioScreen(
                operacionesViewModel = operacionesViewModel,
                session = session,
                onNavigate = onNavigateTopLevel
            )
        }

        composable(Screen.ListaProductos.route) {
            ListaProductosScreen(
                viewModel = productoViewModel,
                puedeGestionar = session.tienePermiso(Permisos.PRODUCTOS_GESTIONAR),
                showTopBar = false,
                onAgregarACompra = if (session.tienePermiso(Permisos.VENTAS_CREAR)) { prod ->
                    operacionesViewModel.agregarProductoAVenta(prod, 1)
                    onNavigateTopLevel(Screen.Ventas.route)
                } else null,
                onNavigateToForm = { codigo ->
                    navController.navigate(Screen.ProductoForm.createRoute(codigo))
                },
                onNavigateToVin = {
                    navController.navigate(Screen.VinConsulta.route)
                }
            )
        }

        composable(
            route = Screen.ProductoForm.route,
            arguments = listOf(navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { backStackEntry ->
            val codigo = backStackEntry.arguments?.getString("codigo")
            LaunchedEffect(codigo) {
                if (!codigo.isNullOrBlank()) productoViewModel.cargarProductoParaEdicion(codigo)
                else productoViewModel.iniciarCreacion()
            }
            ProductoFormScreen(
                viewModel = productoViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.VinConsulta.route) {
            VinConsultaScreen(
                viewModel = productoViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Ventas.route) {
            VentasScreen(viewModel = operacionesViewModel, session = session)
        }

        composable(Screen.Ingresos.route) {
            IngresosScreen(viewModel = operacionesViewModel, session = session)
        }

        composable(Screen.Consumos.route) {
            ConsumoInternoScreen(viewModel = operacionesViewModel, session = session)
        }

        composable(Screen.Devoluciones.route) {
            DevolucionesScreen(viewModel = operacionesViewModel, session = session)
        }

        composable(Screen.Bodega.route) {
            BodegaScreen(viewModel = catalogosViewModel, session = session)
        }

        composable(Screen.Reposicion.route) {
            ReposicionScreen(viewModel = operacionesViewModel)
        }

        composable(Screen.Proveedores.route) {
            ProveedoresScreen(
                viewModel = catalogosViewModel,
                session = session,
                onFiltrarProductosProveedor = { provNombre ->
                    productoViewModel.onProveedorFilterChange(provNombre)
                    onNavigateTopLevel(Screen.ListaProductos.route)
                }
            )
        }

        composable(Screen.Clientes.route) {
            ClientesScreen(viewModel = catalogosViewModel, session = session)
        }

        composable(Screen.Movimientos.route) {
            MovimientosScreen(viewModel = operacionesViewModel)
        }

        composable(Screen.Perfil.route) {
            PerfilScreen(authViewModel = authViewModel)
        }

        composable(Screen.Administracion.route) {
            AdminScreen(authViewModel = authViewModel)
        }
    }
}

private fun buildDrawerItems(session: UsuarioSession): List<NavItem> = buildList {
    add(NavItem(Screen.Inicio, Icons.Default.Home, "Inicio"))
    if (session.tienePermiso(Permisos.PRODUCTOS_VER)) {
        add(NavItem(Screen.ListaProductos, Icons.Default.Inventory2, "Productos"))
    }
    if (session.tieneAlgunPermiso(Permisos.VENTAS_VER, Permisos.VENTAS_VER_PROPIAS, Permisos.VENTAS_CREAR)) {
        val esCliente = session.rol == com.taller.inventario.data.model.RolUsuario.CLIENTE
        add(NavItem(Screen.Ventas, Icons.Default.PointOfSale, if (esCliente) "Comprar" else "Ventas"))
    }
    if (session.tieneAlgunPermiso(Permisos.INGRESOS_VER, Permisos.INGRESOS_CREAR)) {
        add(NavItem(Screen.Ingresos, Icons.Default.AddShoppingCart, "Ingresos"))
    }
    if (session.tieneAlgunPermiso(Permisos.CONSUMOS_VER, Permisos.CONSUMOS_CREAR)) {
        add(NavItem(Screen.Consumos, Icons.Default.Handyman, "Consumo Interno"))
    }
    if (session.tieneAlgunPermiso(Permisos.DEVOLUCIONES_VER, Permisos.DEVOLUCIONES_CREAR)) {
        add(NavItem(Screen.Devoluciones, Icons.Default.AssignmentReturn, "Devoluciones"))
    }
    if (session.tienePermiso(Permisos.UBICACIONES_VER)) {
        add(NavItem(Screen.Bodega, Icons.Default.Place, "Bodega"))
    }
    if (session.tienePermiso(Permisos.REPOSICION_VER)) {
        add(NavItem(Screen.Reposicion, Icons.Default.LocalShipping, "Reposición"))
    }
    if (session.tienePermiso(Permisos.PROVEEDORES_VER)) {
        add(NavItem(Screen.Proveedores, Icons.Default.Business, "Proveedores"))
    }
    if (session.tienePermiso(Permisos.CLIENTES_VER)) {
        add(NavItem(Screen.Clientes, Icons.Default.People, "Clientes"))
    }
    if (session.tienePermiso(Permisos.MOVIMIENTOS_VER)) {
        add(NavItem(Screen.Movimientos, Icons.Default.SwapHoriz, "Movimientos"))
    }
    add(NavItem(Screen.Perfil, Icons.Default.AccountCircle, "Perfil"))
    if (session.tienePermiso(Permisos.ADMIN_USUARIOS)) {
        add(NavItem(Screen.Administracion, Icons.Default.AdminPanelSettings, "Administración"))
    }
}

private fun buildBottomItems(drawerItems: List<NavItem>): List<NavItem> {
    val preferred = listOf(
        Screen.Inicio,
        Screen.ListaProductos,
        Screen.Ventas,
        Screen.Ingresos,
        Screen.Bodega,
        Screen.Perfil
    )
    val selected = preferred.mapNotNull { target -> drawerItems.firstOrNull { it.screen == target } }
    return selected.take(5)
}

/**
 * Sobrecarga de compatibilidad para navegación directa centrada en Productos.
 */
@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: ProductoViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.ListaProductos.route,
        modifier = modifier
    ) {
        composable(route = Screen.ListaProductos.route) {
            ListaProductosScreen(
                viewModel = viewModel,
                onNavigateToForm = { codigo -> navController.navigate(Screen.ProductoForm.createRoute(codigo)) },
                onNavigateToVin = { navController.navigate(Screen.VinConsulta.route) }
            )
        }
        composable(
            route = Screen.ProductoForm.route,
            arguments = listOf(navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { backStackEntry ->
            val codigo = backStackEntry.arguments?.getString("codigo")
            LaunchedEffect(codigo) {
                if (!codigo.isNullOrBlank()) viewModel.cargarProductoParaEdicion(codigo)
                else viewModel.iniciarCreacion()
            }
            ProductoFormScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
        }
        composable(route = Screen.VinConsulta.route) {
            VinConsultaScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
        }
    }
}
