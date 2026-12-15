package com.taller.inventario.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sesion_local")
data class SesionLocalEntity(
    @PrimaryKey val id: Int = 1,
    val token: String,
    val usuarioId: Long,
    val correo: String,
    val nombre: String,
    val telefono: String,
    val rol: String,
    val permisosCsv: String,
    val activo: Boolean
)

@Entity(tableName = "proveedores")
data class ProveedorEntity(
    @PrimaryKey val codigo: String,
    val nombreComercial: String,
    val correo: String,
    val telefono: String = "",
    val categoriasAsociadas: String = "",
    val activo: Boolean = true,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "clientes")
data class ClienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val rutODni: String = "",
    val nombre: String,
    val correo: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val activo: Boolean = true,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "ubicaciones_bodega")
data class UbicacionEntity(
    @PrimaryKey val codigo: String,
    val zona: String,
    val estante: String,
    val repisa: String,
    val descripcion: String = "",
    val activa: Boolean = true,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "movimientos_inventario")
data class MovimientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val operationId: String? = null,
    val fecha: String,
    val tipo: String,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val stockAnterior: Int,
    val stockNuevo: Int,
    val usuarioResponsable: String,
    val referencia: String = "",
    val observaciones: String = "",
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "ventas")
data class VentaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val operationId: String,
    val numeroBoleta: String,
    val clienteId: Long? = null,
    val clienteNombre: String,
    val esMostrador: Boolean,
    val vendedorCorreo: String,
    val vendedorNombre: String,
    val fecha: String,
    val total: Double,
    val estado: String,
    val observaciones: String = "",
    val detallesJson: String,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "ingresos")
data class IngresoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val operationId: String,
    val numeroReferencia: String,
    val proveedorCodigo: String,
    val proveedorNombre: String,
    val fecha: String,
    val usuarioResponsable: String,
    val costoTotal: Double,
    val observaciones: String = "",
    val detallesJson: String,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "consumos_internos")
data class ConsumoInternoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val operationId: String,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val motivo: String,
    val fecha: String,
    val usuarioResponsable: String,
    val observaciones: String = "",
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "devoluciones")
data class DevolucionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val operationId: String,
    val ventaId: Long,
    val numeroBoleta: String,
    val productoCodigo: String,
    val productoNombre: String,
    val cantidad: Int,
    val motivo: String,
    val estadoProducto: String,
    val reincorporadoAlStock: Boolean,
    val fecha: String,
    val usuarioResponsable: String,
    val syncStatus: String = "SINCRONIZADO"
)

@Entity(tableName = "operaciones_pendientes")
data class OperacionPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operationId: String,
    val tipoOperacion: String,
    val payloadJson: String,
    val referenciaLocal: String = "",
    val fechaCreacion: String,
    val ultimoError: String? = null
)
