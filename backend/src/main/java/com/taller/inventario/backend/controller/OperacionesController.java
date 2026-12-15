package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.OperacionesDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.model.enums.TipoMovimiento;
import com.taller.inventario.backend.security.AuthInterceptor;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.OperacionesService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class OperacionesController {

    private final OperacionesService operacionesService;

    public OperacionesController(OperacionesService operacionesService) {
        this.operacionesService = operacionesService;
    }

    @GetMapping("/dashboard")
    @RequirePermission
    public ResponseEntity<DashboardResumenResponse> dashboard() {
        return ResponseEntity.ok(operacionesService.obtenerDashboardResumen());
    }

    // --- Ventas ---

    @GetMapping("/ventas")
    @RequirePermission(value = {Permiso.VENTAS_VER, Permiso.VENTAS_VER_PROPIAS}, anyOf = true)
    public ResponseEntity<List<Venta>> listarVentas(HttpServletRequest request) {
        Usuario usuario = (Usuario) request.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (usuario != null && !usuario.tienePermiso(Permiso.VENTAS_VER)) {
            return ResponseEntity.ok(operacionesService.listarVentasDeUsuario(usuario));
        }
        return ResponseEntity.ok(operacionesService.listarVentas());
    }

    @GetMapping("/ventas/{id}")
    @RequirePermission(value = {Permiso.VENTAS_VER, Permiso.VENTAS_VER_PROPIAS}, anyOf = true)
    public ResponseEntity<Venta> obtenerVenta(HttpServletRequest request, @PathVariable Long id) {
        Venta venta = operacionesService.obtenerVenta(id);
        Usuario usuario = (Usuario) request.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (usuario != null && !usuario.tienePermiso(Permiso.VENTAS_VER)
                && !venta.getVendedorCorreo().equalsIgnoreCase(usuario.getCorreo())) {
            throw new com.taller.inventario.backend.exception.ForbiddenException("No tienes permiso para ver esta compra");
        }
        return ResponseEntity.ok(venta);
    }

    @PostMapping("/ventas")
    @RequirePermission(Permiso.VENTAS_CREAR)
    public ResponseEntity<Venta> registrarVenta(
            HttpServletRequest httpRequest,
            @Valid @RequestBody CrearVentaRequest request) {
        Usuario responsable = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.status(HttpStatus.CREATED).body(operacionesService.registrarVenta(request, responsable));
    }

    // --- Ingresos / Compras ---

    @GetMapping("/ingresos")
    @RequirePermission(Permiso.INGRESOS_VER)
    public ResponseEntity<List<Ingreso>> listarIngresos() {
        return ResponseEntity.ok(operacionesService.listarIngresos());
    }

    @GetMapping("/ingresos/{id}")
    @RequirePermission(Permiso.INGRESOS_VER)
    public ResponseEntity<Ingreso> obtenerIngreso(@PathVariable Long id) {
        return ResponseEntity.ok(operacionesService.obtenerIngreso(id));
    }

    @PostMapping("/ingresos")
    @RequirePermission(Permiso.INGRESOS_CREAR)
    public ResponseEntity<Ingreso> registrarIngreso(
            HttpServletRequest httpRequest,
            @Valid @RequestBody CrearIngresoRequest request) {
        Usuario responsable = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.status(HttpStatus.CREATED).body(operacionesService.registrarIngreso(request, responsable));
    }

    // --- Consumos Internos ---

    @GetMapping("/consumos")
    @RequirePermission(Permiso.CONSUMOS_VER)
    public ResponseEntity<List<ConsumoInterno>> listarConsumos() {
        return ResponseEntity.ok(operacionesService.listarConsumos());
    }

    @PostMapping("/consumos")
    @RequirePermission(Permiso.CONSUMOS_CREAR)
    public ResponseEntity<ConsumoInterno> registrarConsumo(
            HttpServletRequest httpRequest,
            @Valid @RequestBody CrearConsumoRequest request) {
        Usuario responsable = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.status(HttpStatus.CREATED).body(operacionesService.registrarConsumo(request, responsable));
    }

    // --- Devoluciones ---

    @GetMapping("/devoluciones")
    @RequirePermission(Permiso.DEVOLUCIONES_VER)
    public ResponseEntity<List<Devolucion>> listarDevoluciones() {
        return ResponseEntity.ok(operacionesService.listarDevoluciones());
    }

    @PostMapping("/devoluciones")
    @RequirePermission(Permiso.DEVOLUCIONES_CREAR)
    public ResponseEntity<Devolucion> registrarDevolucion(
            HttpServletRequest httpRequest,
            @Valid @RequestBody CrearDevolucionRequest request) {
        Usuario responsable = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.status(HttpStatus.CREATED).body(operacionesService.registrarDevolucion(request, responsable));
    }

    // --- Movimientos de Inventario ---

    @GetMapping("/movimientos")
    @RequirePermission(Permiso.MOVIMIENTOS_VER)
    public ResponseEntity<List<MovimientoInventario>> listarMovimientos(
            @RequestParam(required = false) TipoMovimiento tipo,
            @RequestParam(required = false) String productoCodigo) {
        return ResponseEntity.ok(operacionesService.listarMovimientos(tipo, productoCodigo));
    }

    // --- Reposición agrupada por proveedor ---

    @GetMapping("/reposicion")
    @RequirePermission(Permiso.REPOSICION_VER)
    public ResponseEntity<List<ReposicionProveedorGroup>> obtenerReposicion() {
        return ResponseEntity.ok(operacionesService.obtenerReposicionAgrupadaPorProveedor());
    }
}
