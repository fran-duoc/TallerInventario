package com.taller.inventario.ui.navigation

sealed class Screen(val route: String, val titulo: String) {
    data object Login : Screen("login", "Iniciar Sesión")
    data object Registro : Screen("registro", "Registro")
    data object RecuperarPassword : Screen("recuperar_password", "Recuperar Contraseña")

    data object Inicio : Screen("inicio", "Inicio")
    data object ListaProductos : Screen("lista_productos", "Productos")
    data object ProductoForm : Screen("producto_form?codigo={codigo}", "Formulario Producto") {
        fun createRoute(codigo: String? = null): String {
            return if (!codigo.isNullOrBlank()) {
                "producto_form?codigo=$codigo"
            } else {
                "producto_form"
            }
        }
    }
    data object VinConsulta : Screen("vin_consulta", "Consulta VIN")
    data object Ventas : Screen("ventas", "Ventas")
    data object Ingresos : Screen("ingresos", "Ingresos")
    data object Consumos : Screen("consumos", "Consumo Interno")
    data object Devoluciones : Screen("devoluciones", "Devoluciones")
    data object Bodega : Screen("bodega", "Ubicación en Bodega")
    data object Reposicion : Screen("reposicion", "Reposición")
    data object Proveedores : Screen("proveedores", "Proveedores")
    data object Clientes : Screen("clientes", "Clientes")
    data object Movimientos : Screen("movimientos", "Movimientos")
    data object Perfil : Screen("perfil", "Perfil")
    data object Administracion : Screen("administracion", "Administración")
}
