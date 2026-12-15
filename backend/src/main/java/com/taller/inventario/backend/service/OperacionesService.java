package com.taller.inventario.backend.service;

import com.taller.inventario.backend.model.dto.OperacionesDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.TipoMovimiento;

import java.util.List;

public interface OperacionesService {
    List<Venta> listarVentas();
    List<Venta> listarVentasDeUsuario(Usuario usuario);
    Venta obtenerVenta(Long id);
    Venta registrarVenta(CrearVentaRequest request, Usuario responsable);

    List<Ingreso> listarIngresos();
    Ingreso obtenerIngreso(Long id);
    Ingreso registrarIngreso(CrearIngresoRequest request, Usuario responsable);

    List<ConsumoInterno> listarConsumos();
    ConsumoInterno registrarConsumo(CrearConsumoRequest request, Usuario responsable);

    List<Devolucion> listarDevoluciones();
    Devolucion registrarDevolucion(CrearDevolucionRequest request, Usuario responsable);

    List<MovimientoInventario> listarMovimientos(TipoMovimiento tipo, String productoCodigo);
    List<ReposicionProveedorGroup> obtenerReposicionAgrupadaPorProveedor();
    DashboardResumenResponse obtenerDashboardResumen();
}
