package com.taller.inventario

import com.taller.inventario.data.local.EstadoInventario
import com.taller.inventario.data.local.ProductoEntity
import com.taller.inventario.data.model.Permisos
import com.taller.inventario.data.model.RolUsuario
import com.taller.inventario.data.model.UsuarioSession
import com.taller.inventario.data.remote.dto.ReposicionProductoItemDto
import com.taller.inventario.data.remote.dto.ReposicionProveedorGroupDto
import com.taller.inventario.util.EmailHelper
import org.junit.Assert.*
import org.junit.Test

class UtilsAndModelsTest {

    @Test
    fun emailHelper_construyeBorradorAgrupadoCorrectamente() {
        val grupo = ReposicionProveedorGroupDto(
            proveedorCodigo = "PROV-1",
            proveedorNombre = "Lubricentro Central",
            proveedorCorreo = "pedidos@lubricentro.cl",
            proveedorTelefono = "+5691234",
            productos = listOf(
                ReposicionProductoItemDto("LUB-1", "Aceite 5W30", "Castrol", "Bidón", 2, 5, 8, 20000.0, "BAJO_STOCK")
            )
        )
        val cuerpo = EmailHelper.construirCuerpoReposicion(grupo)
        assertTrue(cuerpo.contains("Lubricentro Central"))
        assertTrue(cuerpo.contains("LUB-1"))
        assertTrue(cuerpo.contains("8 Bidón"))
    }

    @Test
    fun rolYPermisos_verificaRolesYConversiones() {
        assertEquals(RolUsuario.ADMINISTRADOR, RolUsuario.fromString("ADMINISTRADOR"))
        assertEquals(RolUsuario.CLIENTE, RolUsuario.fromString("desconocido"))

        val vendPerms = Permisos.defaultsForRol(RolUsuario.VENDEDOR)
        assertTrue(vendPerms.contains(Permisos.VENTAS_CREAR))
        assertFalse(vendPerms.contains(Permisos.ADMIN_USUARIOS))

        val cliPerms = Permisos.defaultsForRol(RolUsuario.CLIENTE)
        assertTrue(cliPerms.contains(Permisos.PRODUCTOS_VER))
        assertTrue(cliPerms.contains(Permisos.VENTAS_CREAR))
        assertTrue(cliPerms.contains(Permisos.VENTAS_VER_PROPIAS))
        assertFalse(cliPerms.contains(Permisos.PRODUCTOS_GESTIONAR))

        val session = UsuarioSession(
            token = "tok",
            usuarioId = 3L,
            correo = "v@t.cl",
            nombre = "Vend",
            telefono = "",
            rol = RolUsuario.VENDEDOR,
            permisos = vendPerms
        )
        val local = session.toLocalEntity()
        val restored = UsuarioSession.fromLocal(local)
        assertEquals(RolUsuario.VENDEDOR, restored.rol)
        assertTrue(restored.tienePermiso(Permisos.VENTAS_CREAR))
        assertFalse(restored.tienePermiso(Permisos.ADMIN_USUARIOS))
    }

    @Test
    fun productoEntity_calculaEstadoYUbicacionYReposicion() {
        val agotado = ProductoEntity("C1", "P1", "M1", "Cat", "Un", 0, 4, 100.0, 200.0, "ZA", "E1", "N1", "Prov", "AGOTADO")
        assertEquals(EstadoInventario.AGOTADO, agotado.estadoInventario)
        assertEquals(8, agotado.cantidadSugeridaReposicion)
        assertEquals("ZA • E1 • N1", agotado.ubicacionCompleta)

        val bajo = agotado.copy(cantidad = 3)
        assertEquals(EstadoInventario.BAJO_STOCK, bajo.estadoInventario)
        assertEquals(5, bajo.cantidadSugeridaReposicion)

        val ok = agotado.copy(cantidad = 10)
        assertEquals(EstadoInventario.DISPONIBLE, ok.estadoInventario)
        assertEquals(0, ok.cantidadSugeridaReposicion)
    }
}
