package com.taller.inventario.backend.service;

import com.taller.inventario.backend.model.dto.AdminDtos.*;
import com.taller.inventario.backend.model.dto.CatalogosDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.*;
import com.taller.inventario.backend.service.impl.AdminServiceImpl;
import com.taller.inventario.backend.service.impl.CatalogosServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogosYAdminServiceTest {

    @Mock private ProveedorRepository proveedorRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private UbicacionBodegaRepository ubicacionRepository;
    @Mock private ProductoRepository productoRepository;
    @Mock private VentaRepository ventaRepository;
    @Mock private MovimientoInventarioRepository movimientoRepository;

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ConfiguracionSistemaRepository configRepository;

    @InjectMocks private CatalogosServiceImpl catalogosService;
    @InjectMocks private AdminServiceImpl adminService;

    @Test
    void asignarUbicacionAProducto_ActualizaProductoYRegistraMovimiento() {
        Producto prod = new Producto("P1", "Filtro", "Bosch", "Filtros", "Un", 10, 2, 1000.0, 2000.0,
                "Zona A", "E1", "R1", "Prov", "DISPONIBLE");
        when(productoRepository.findById("P1")).thenReturn(Optional.of(prod));
        when(productoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(ubicacionRepository.existsById(anyString())).thenReturn(false);

        AsignarUbicacionRequest req = new AsignarUbicacionRequest();
        req.setProductoCodigo("P1");
        req.setZona("Zona Z");
        req.setEstante("Estante 9");
        req.setRepisa("Nivel 3");

        Usuario admin = new Usuario("admin@taller.cl", "Admin", "", "h", RolUsuario.ADMINISTRADOR, true);
        var res = catalogosService.asignarUbicacionAProducto(req, admin);

        assertEquals("Zona Z", res.getUbicacionZona());
        assertEquals("Estante 9", res.getUbicacionEstante());
        assertEquals("Nivel 3", res.getUbicacionRepisa());
        verify(movimientoRepository, times(1)).save(any(MovimientoInventario.class));
    }

    @Test
    void adminActualizaRolYPermisos() {
        Usuario user = new Usuario("v@taller.cl", "Vend", "", "h", RolUsuario.VENDEDOR, true);
        user.setId(2L);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(user));
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ActualizarRolPermisosRequest req = new ActualizarRolPermisosRequest();
        req.setRol(RolUsuario.ENCARGADO_DE_BODEGA);
        req.setPermisos(Set.of("PRODUCTOS_VER", "UBICACIONES_GESTIONAR"));

        var dto = adminService.actualizarRolYPermisos(2L, req);
        assertEquals(RolUsuario.ENCARGADO_DE_BODEGA, dto.getRol());
        assertTrue(dto.getPermisos().contains("UBICACIONES_GESTIONAR"));
    }
}
