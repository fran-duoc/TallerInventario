package com.taller.inventario.data.model

import com.google.gson.Gson
import com.taller.inventario.data.local.SesionLocalEntity
import com.taller.inventario.data.remote.dto.UsuarioDto
import retrofit2.Response

enum class RolUsuario(val etiqueta: String) {
    ADMINISTRADOR("Administrador"),
    VENDEDOR("Vendedor"),
    ENCARGADO_DE_BODEGA("Encargado de Bodega"),
    CLIENTE("Cliente");

    companion object {
        fun fromString(value: String?): RolUsuario {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: CLIENTE
        }
    }
}

object Permisos {
    const val PRODUCTOS_VER = "PRODUCTOS_VER"
    const val PRODUCTOS_GESTIONAR = "PRODUCTOS_GESTIONAR"
    const val VENTAS_VER = "VENTAS_VER"
    const val VENTAS_VER_PROPIAS = "VENTAS_VER_PROPIAS"
    const val VENTAS_CREAR = "VENTAS_CREAR"
    const val INGRESOS_VER = "INGRESOS_VER"
    const val INGRESOS_CREAR = "INGRESOS_CREAR"
    const val CONSUMOS_VER = "CONSUMOS_VER"
    const val CONSUMOS_CREAR = "CONSUMOS_CREAR"
    const val DEVOLUCIONES_VER = "DEVOLUCIONES_VER"
    const val DEVOLUCIONES_CREAR = "DEVOLUCIONES_CREAR"
    const val UBICACIONES_VER = "UBICACIONES_VER"
    const val UBICACIONES_GESTIONAR = "UBICACIONES_GESTIONAR"
    const val REPOSICION_VER = "REPOSICION_VER"
    const val REPOSICION_SOLICITAR = "REPOSICION_SOLICITAR"
    const val PROVEEDORES_VER = "PROVEEDORES_VER"
    const val PROVEEDORES_GESTIONAR = "PROVEEDORES_GESTIONAR"
    const val CLIENTES_VER = "CLIENTES_VER"
    const val CLIENTES_GESTIONAR = "CLIENTES_GESTIONAR"
    const val MOVIMIENTOS_VER = "MOVIMIENTOS_VER"
    const val PERFIL_EDITAR = "PERFIL_EDITAR"
    const val ADMIN_USUARIOS = "ADMIN_USUARIOS"
    const val ADMIN_CONFIG = "ADMIN_CONFIG"

    fun defaultsForRol(rol: RolUsuario): Set<String> = when (rol) {
        RolUsuario.ADMINISTRADOR -> setOf(
            PRODUCTOS_VER, PRODUCTOS_GESTIONAR, VENTAS_VER, VENTAS_VER_PROPIAS, VENTAS_CREAR,
            INGRESOS_VER, INGRESOS_CREAR, CONSUMOS_VER, CONSUMOS_CREAR, DEVOLUCIONES_VER, DEVOLUCIONES_CREAR,
            UBICACIONES_VER, UBICACIONES_GESTIONAR, REPOSICION_VER, REPOSICION_SOLICITAR,
            PROVEEDORES_VER, PROVEEDORES_GESTIONAR, CLIENTES_VER, CLIENTES_GESTIONAR,
            MOVIMIENTOS_VER, PERFIL_EDITAR, ADMIN_USUARIOS, ADMIN_CONFIG
        )
        RolUsuario.CLIENTE -> setOf(PRODUCTOS_VER, VENTAS_CREAR, VENTAS_VER_PROPIAS, PERFIL_EDITAR)
        RolUsuario.VENDEDOR -> setOf(
            PRODUCTOS_VER, UBICACIONES_VER, VENTAS_VER, VENTAS_CREAR,
            CLIENTES_VER, CLIENTES_GESTIONAR, PERFIL_EDITAR
        )
        RolUsuario.ENCARGADO_DE_BODEGA -> setOf(
            PRODUCTOS_VER, PRODUCTOS_GESTIONAR, INGRESOS_VER, INGRESOS_CREAR,
            CONSUMOS_VER, CONSUMOS_CREAR, DEVOLUCIONES_VER, DEVOLUCIONES_CREAR,
            UBICACIONES_VER, UBICACIONES_GESTIONAR, REPOSICION_VER, REPOSICION_SOLICITAR,
            PROVEEDORES_VER, PROVEEDORES_GESTIONAR, MOVIMIENTOS_VER, PERFIL_EDITAR
        )
    }
}

data class UsuarioSession(
    val token: String,
    val usuarioId: Long,
    val correo: String,
    val nombre: String,
    val telefono: String,
    val rol: RolUsuario,
    val permisos: Set<String>,
    val isOfflineSession: Boolean = false
) {
    fun tienePermiso(permiso: String): Boolean {
        return rol == RolUsuario.ADMINISTRADOR && permisos.isEmpty() || permisos.contains(permiso)
    }

    fun tieneAlgunPermiso(vararg requeridos: String): Boolean {
        return requeridos.any { tienePermiso(it) }
    }

    fun toLocalEntity(): SesionLocalEntity = SesionLocalEntity(
        id = 1,
        token = token,
        usuarioId = usuarioId,
        correo = correo,
        nombre = nombre,
        telefono = telefono,
        rol = rol.name,
        permisosCsv = permisos.sorted().joinToString(","),
        activo = true
    )

    companion object {
        fun fromDto(token: String, dto: UsuarioDto): UsuarioSession {
            val rol = RolUsuario.fromString(dto.rol)
            val perms = if (dto.permisos.isNotEmpty()) dto.permisos else Permisos.defaultsForRol(rol)
            return UsuarioSession(
                token = token,
                usuarioId = dto.id,
                correo = dto.correo,
                nombre = dto.nombre,
                telefono = dto.telefono ?: "",
                rol = rol,
                permisos = perms,
                isOfflineSession = false
            )
        }

        fun fromLocal(entity: SesionLocalEntity): UsuarioSession {
            val rol = RolUsuario.fromString(entity.rol)
            val perms = entity.permisosCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            return UsuarioSession(
                token = entity.token,
                usuarioId = entity.usuarioId,
                correo = entity.correo,
                nombre = entity.nombre,
                telefono = entity.telefono,
                rol = rol,
                permisos = if (perms.isNotEmpty()) perms else Permisos.defaultsForRol(rol),
                isOfflineSession = entity.token.startsWith("OFFLINE-")
            )
        }
    }
}

private data class BackendErrorBody(
    val message: String? = null,
    val error: String? = null
)

fun <T> parseBackendError(response: Response<T>, defaultMsg: String = "Error en el servidor"): String {
    return try {
        val raw = response.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            val parsed = Gson().fromJson(raw, BackendErrorBody::class.java)
            parsed?.message?.takeIf { it.isNotBlank() }
                ?: parsed?.error?.takeIf { it.isNotBlank() }
                ?: "$defaultMsg (HTTP ${response.code()})"
        } else {
            "$defaultMsg (HTTP ${response.code()})"
        }
    } catch (_: Exception) {
        "$defaultMsg (HTTP ${response.code()})"
    }
}
