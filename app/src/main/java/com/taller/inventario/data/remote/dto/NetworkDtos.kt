package com.taller.inventario.data.remote.dto

import com.google.gson.annotations.SerializedName

// --- Autenticación y Usuarios ---

data class LoginRequestDto(
    val correo: String,
    val password: String
)

data class RegistroRequestDto(
    val correo: String,
    val nombre: String,
    val telefono: String = "",
    val password: String
)

data class RecuperarPasswordRequestDto(
    val correo: String,
    val nuevaPassword: String
)

data class ActualizarPerfilRequestDto(
    val nombre: String,
    val telefono: String,
    val correo: String
)

data class CambiarPasswordRequestDto(
    val passwordActual: String,
    val nuevaPassword: String
)

data class UsuarioDto(
    val id: Long,
    val correo: String,
    val nombre: String,
    val telefono: String? = "",
    val rol: String,
    val permisos: Set<String> = emptySet(),
    val activo: Boolean = true
)

data class AuthResponseDto(
    val token: String,
    val usuario: UsuarioDto
)

data class MessageResponseDto(
    val message: String? = null
)

// --- Administración ---

data class CrearUsuarioAdminRequestDto(
    val correo: String,
    val nombre: String,
    val telefono: String = "",
    val password: String,
    val rol: String
)

data class ActualizarRolPermisosRequestDto(
    val rol: String,
    val permisos: Set<String>? = null
)

data class ActualizarEstadoUsuarioRequestDto(
    val activo: Boolean
)

data class CatalogoRolesPermisosDto(
    val roles: List<String> = emptyList(),
    val permisosDisponibles: List<String> = emptyList()
)

data class ConfiguracionSistemaDto(
    val clave: String,
    val valor: String,
    val descripcion: String? = ""
)

data class ActualizarConfiguracionRequestDto(
    val valor: String,
    val descripcion: String? = null
)

// --- Catálogos ---

data class ProveedorDto(
    val codigo: String,
    val nombreComercial: String,
    val correo: String,
    val telefono: String? = "",
    val categoriasAsociadas: String? = "",
    val activo: Boolean = true
)

data class ClienteDto(
    val id: Long? = null,
    val rutODni: String? = "",
    val nombre: String,
    val correo: String? = "",
    val telefono: String? = "",
    val direccion: String? = "",
    val activo: Boolean = true
)

data class UbicacionBodegaDto(
    val codigo: String,
    val zona: String,
    val estante: String,
    val repisa: String,
    val descripcion: String? = "",
    val activa: Boolean = true
)

data class AsignarUbicacionRequestDto(
    val productoCodigo: String,
    val zona: String,
    val estante: String,
    val repisa: String,
    val observaciones: String? = null
)

// --- Operaciones de Inventario ---

data class ItemVentaRequestDto(
    val productoCodigo: String,
    val cantidad: Int
)

data class CrearVentaRequestDto(
    val operationId: String,
    val clienteId: Long? = null,
    val clienteNombre: String? = null,
    val esMostrador: Boolean = true,
    val observaciones: String? = null,
    val items: List<ItemVentaRequestDto>
)

data class DetalleVentaDto(
    val id: Long? = null,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val cantidadDevuelta: Int = 0,
    val precioUnitario: Double,
    val subtotal: Double
)

data class VentaDto(
    val id: Long? = null,
    val operationId: String? = null,
    val numeroBoleta: String,
    val clienteId: Long? = null,
    val clienteNombre: String,
    val esMostrador: Boolean,
    val vendedorCorreo: String,
    val vendedorNombre: String,
    val fecha: String,
    val total: Double,
    val estado: String,
    val observaciones: String? = "",
    val detalles: List<DetalleVentaDto> = emptyList()
)

data class ItemIngresoRequestDto(
    val productoCodigo: String,
    val cantidad: Int,
    val costoUnitario: Double
)

data class CrearIngresoRequestDto(
    val operationId: String,
    val proveedorCodigo: String,
    val numeroReferencia: String? = null,
    val observaciones: String? = null,
    val items: List<ItemIngresoRequestDto>
)

data class DetalleIngresoDto(
    val id: Long? = null,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val costoUnitario: Double,
    val subtotal: Double
)

data class IngresoDto(
    val id: Long? = null,
    val operationId: String? = null,
    val numeroReferencia: String,
    val proveedorCodigo: String,
    val proveedorNombre: String,
    val fecha: String,
    val usuarioResponsable: String,
    val costoTotal: Double,
    val observaciones: String? = "",
    val detalles: List<DetalleIngresoDto> = emptyList()
)

data class CrearConsumoRequestDto(
    val operationId: String,
    val productoCodigo: String,
    val cantidad: Int,
    val motivo: String,
    val observaciones: String? = null
)

data class ConsumoInternoDto(
    val id: Long? = null,
    val operationId: String? = null,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val motivo: String,
    val fecha: String,
    val usuarioResponsable: String,
    val observaciones: String? = ""
)

data class CrearDevolucionRequestDto(
    val operationId: String,
    val ventaId: Long,
    val productoCodigo: String,
    val cantidad: Int,
    val motivo: String,
    val estadoProducto: String // BUEN_ESTADO | DANADO
)

data class DevolucionDto(
    val id: Long? = null,
    val operationId: String? = null,
    val ventaId: Long,
    val numeroBoleta: String,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val motivo: String,
    val estadoProducto: String,
    val reincorporadoAlStock: Boolean,
    val fecha: String,
    val usuarioResponsable: String
)

data class MovimientoInventarioDto(
    val id: Long? = null,
    val operationId: String? = null,
    val fecha: String,
    val tipo: String,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val stockAnterior: Int,
    val stockNuevo: Int,
    val usuarioResponsable: String,
    val referencia: String? = "",
    val observaciones: String? = ""
)

data class ReposicionProductoItemDto(
    val codigo: String,
    val nombre: String,
    val marca: String,
    val unidadMedida: String,
    val cantidadActual: Int,
    val stockMinimo: Int,
    val cantidadSugerida: Int,
    val precioCompra: Double,
    val estado: String
)

data class ReposicionProveedorGroupDto(
    val proveedorCodigo: String,
    val proveedorNombre: String,
    val proveedorCorreo: String? = "",
    val proveedorTelefono: String? = "",
    val productos: List<ReposicionProductoItemDto> = emptyList()
)

data class DashboardResumenDto(
    val totalProductos: Long,
    val stockTotalUnidades: Long,
    val productosBajoStock: Long,
    val productosAgotados: Long,
    val ultimasVentas: List<VentaDto> = emptyList(),
    val ultimosIngresos: List<IngresoDto> = emptyList(),
    val movimientosRecientes: List<MovimientoInventarioDto> = emptyList()
)
