package com.taller.inventario.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taller.inventario.backend.model.dto.AdminDtos.*;
import com.taller.inventario.backend.model.dto.AuthDtos.*;
import com.taller.inventario.backend.model.dto.CatalogosDtos.*;
import com.taller.inventario.backend.model.dto.OperacionesDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.EstadoDevolucion;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.model.enums.TipoMovimiento;
import com.taller.inventario.backend.service.AdminService;
import com.taller.inventario.backend.service.AuthService;
import com.taller.inventario.backend.service.CatalogosService;
import com.taller.inventario.backend.service.OperacionesService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
        AuthController.class,
        AdminController.class,
        ProveedorController.class,
        ClienteController.class,
        UbicacionController.class,
        OperacionesController.class
})
class NuevosControllersTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AuthService authService;
    @MockBean private AdminService adminService;
    @MockBean private CatalogosService catalogosService;
    @MockBean private OperacionesService operacionesService;

    private static final String AUTH = "Bearer tok-admin";

    @BeforeEach
    void setUp() {
        Usuario admin = new Usuario("admin@taller.cl", "Admin", "", "h", RolUsuario.ADMINISTRADOR, true);
        admin.setId(1L);
        when(authService.validarToken("tok-admin")).thenReturn(admin);
    }

    @Test
    void authEndpoints_funcionan() throws Exception {
        UsuarioDto dto = new UsuarioDto();
        dto.setId(1L);
        dto.setCorreo("admin@taller.cl");
        dto.setNombre("Admin");
        dto.setRol(RolUsuario.ADMINISTRADOR);
        dto.setPermisos(Set.of("ADMIN_USUARIOS"));
        dto.setActivo(true);
        when(authService.login(any())).thenReturn(new AuthResponse("tok", dto));
        when(authService.registrarCliente(any())).thenReturn(new AuthResponse("tok2", dto));
        when(authService.obtenerPerfil(any())).thenReturn(dto);

        LoginRequest login = new LoginRequest();
        login.setCorreo("admin@taller.cl");
        login.setPassword("Admin123!");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"));

        RegistroRequest reg = new RegistroRequest();
        reg.setCorreo("nuevo@correo.cl");
        reg.setNombre("Nuevo");
        reg.setPassword("Clave123!");
        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/auth/perfil").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("admin@taller.cl"));
    }

    @Test
    void adminYCatalogosEndpoints_funcionan() throws Exception {
        when(adminService.listarUsuarios()).thenReturn(List.of());
        when(adminService.listarConfiguraciones()).thenReturn(List.of(new ConfiguracionSistema("K", "V", "D")));
        when(adminService.obtenerCatalogoRolesPermisos()).thenReturn(new CatalogoRolesPermisosResponse(List.of("ADMINISTRADOR"), List.of("ADMIN_USUARIOS")));

        mockMvc.perform(get("/api/admin/usuarios").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/configuracion").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/roles-permisos").header("Authorization", AUTH)).andExpect(status().isOk());

        Proveedor prov = new Proveedor("P1", "Prov 1", "p@p.cl", "123", "Filtros", true);
        when(catalogosService.listarProveedores(false)).thenReturn(List.of(prov));
        when(catalogosService.crearProveedor(any())).thenReturn(prov);
        mockMvc.perform(get("/api/proveedores").header("Authorization", AUTH)).andExpect(status().isOk());

        ProveedorRequest pReq = new ProveedorRequest();
        pReq.setCodigo("P1");
        pReq.setNombreComercial("Prov 1");
        pReq.setCorreo("p@p.cl");
        mockMvc.perform(post("/api/proveedores").header("Authorization", AUTH).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(pReq)))
                .andExpect(status().isCreated());

        when(catalogosService.listarClientes(null)).thenReturn(List.of(new Cliente("1-9", "Juan", "j@c.cl", "1", "D")));
        mockMvc.perform(get("/api/clientes").header("Authorization", AUTH)).andExpect(status().isOk());

        when(catalogosService.listarUbicaciones()).thenReturn(List.of(new UbicacionBodega("U1", "ZA", "E1", "N1", "D", true)));
        mockMvc.perform(get("/api/ubicaciones").header("Authorization", AUTH)).andExpect(status().isOk());
    }

    @Test
    void operacionesEndpoints_funcionan() throws Exception {
        when(operacionesService.obtenerDashboardResumen()).thenReturn(
                new DashboardResumenResponse(5, 30, 1, 1, List.of(), List.of(), List.of())
        );
        mockMvc.perform(get("/api/dashboard").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProductos").value(5));

        when(operacionesService.listarVentas()).thenReturn(List.of());
        when(operacionesService.listarIngresos()).thenReturn(List.of());
        when(operacionesService.listarConsumos()).thenReturn(List.of());
        when(operacionesService.listarDevoluciones()).thenReturn(List.of());
        when(operacionesService.listarMovimientos(any(), any())).thenReturn(List.of());
        when(operacionesService.obtenerReposicionAgrupadaPorProveedor()).thenReturn(List.of());

        mockMvc.perform(get("/api/ventas").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/ingresos").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/consumos").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/devoluciones").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/movimientos").header("Authorization", AUTH)).andExpect(status().isOk());
        mockMvc.perform(get("/api/reposicion").header("Authorization", AUTH)).andExpect(status().isOk());

        CrearConsumoRequest consReq = new CrearConsumoRequest();
        consReq.setProductoCodigo("P1");
        consReq.setCantidad(1);
        consReq.setMotivo("Taller");
        when(operacionesService.registrarConsumo(any(), any())).thenReturn(new ConsumoInterno());
        mockMvc.perform(post("/api/consumos").header("Authorization", AUTH).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(consReq)))
                .andExpect(status().isCreated());

        CrearDevolucionRequest devReq = new CrearDevolucionRequest();
        devReq.setVentaId(1L);
        devReq.setProductoCodigo("P1");
        devReq.setCantidad(1);
        devReq.setMotivo("Cambio");
        devReq.setEstadoProducto(EstadoDevolucion.BUEN_ESTADO);
        when(operacionesService.registrarDevolucion(any(), any())).thenReturn(new Devolucion());
        mockMvc.perform(post("/api/devoluciones").header("Authorization", AUTH).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(devReq)))
                .andExpect(status().isCreated());
    }
}
