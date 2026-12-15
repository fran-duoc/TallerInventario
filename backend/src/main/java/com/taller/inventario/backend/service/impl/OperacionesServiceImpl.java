package com.taller.inventario.backend.service.impl;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.exception.ResourceNotFoundException;
import com.taller.inventario.backend.model.dto.OperacionesDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.EstadoDevolucion;
import com.taller.inventario.backend.model.enums.TipoMovimiento;
import com.taller.inventario.backend.repository.*;
import com.taller.inventario.backend.service.OperacionesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional
public class OperacionesServiceImpl implements OperacionesService {

    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final ClienteRepository clienteRepository;
    private final VentaRepository ventaRepository;
    private final IngresoRepository ingresoRepository;
    private final ConsumoInternoRepository consumoRepository;
    private final DevolucionRepository devolucionRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public OperacionesServiceImpl(ProductoRepository productoRepository,
                                  ProveedorRepository proveedorRepository,
                                  ClienteRepository clienteRepository,
                                  VentaRepository ventaRepository,
                                  IngresoRepository ingresoRepository,
                                  ConsumoInternoRepository consumoRepository,
                                  DevolucionRepository devolucionRepository,
                                  MovimientoInventarioRepository movimientoRepository) {
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.clienteRepository = clienteRepository;
        this.ventaRepository = ventaRepository;
        this.ingresoRepository = ingresoRepository;
        this.consumoRepository = consumoRepository;
        this.devolucionRepository = devolucionRepository;
        this.movimientoRepository = movimientoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venta> listarVentas() {
        return ventaRepository.findAllByOrderByFechaDescIdDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venta> listarVentasDeUsuario(Usuario usuario) {
        return ventaRepository.findByVendedorCorreoIgnoreCaseOrderByFechaDescIdDesc(usuario.getCorreo());
    }

    @Override
    @Transactional(readOnly = true)
    public Venta obtenerVenta(Long id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada: " + id));
    }

    @Override
    public Venta registrarVenta(CrearVentaRequest request, Usuario responsable) {
        String opId = normalizarOperationId(request.getOperationId());
        if (opId != null) {
            Optional<Venta> existente = ventaRepository.findByOperationId(opId);
            if (existente.isPresent()) {
                return existente.get();
            }
        }

        Venta venta = new Venta();
        venta.setOperationId(opId);
        venta.setNumeroBoleta("BOL-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "-" + (int) (Math.random() * 900 + 100));
        venta.setFecha(LocalDateTime.now());
        venta.setVendedorCorreo(responsable.getCorreo());
        venta.setVendedorNombre(responsable.getNombre());
        venta.setObservaciones(request.getObservaciones());

        if (responsable.getRol() == com.taller.inventario.backend.model.enums.RolUsuario.CLIENTE) {
            venta.setEsMostrador(true);
            venta.setClienteId(null);
            venta.setClienteNombre(responsable.getNombre());
        } else if (!request.isEsMostrador() && request.getClienteId() != null) {
            Cliente cliente = clienteRepository.findById(request.getClienteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + request.getClienteId()));
            venta.setClienteId(cliente.getId());
            venta.setClienteNombre(cliente.getNombre());
            venta.setEsMostrador(false);
        } else {
            venta.setEsMostrador(true);
            venta.setClienteId(null);
            venta.setClienteNombre((request.getClienteNombre() != null && !request.getClienteNombre().isBlank())
                    ? request.getClienteNombre().trim()
                    : "Cliente Mostrador");
        }

        double total = 0.0;
        List<MovimientoInventario> movimientos = new ArrayList<>();

        for (ItemVentaRequest item : request.getItems()) {
            String cod = item.getProductoCodigo().trim().toUpperCase();
            Producto producto = productoRepository.findById(cod)
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + cod));

            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new BusinessRuleException("La cantidad vendida debe ser mayor a 0 para: " + cod);
            }
            if (producto.getCantidad() < item.getCantidad()) {
                throw new BusinessRuleException(String.format(
                        "Stock insuficiente para '%s' (%s). Disponible: %d, solicitado: %d",
                        producto.getNombre(), producto.getCodigo(), producto.getCantidad(), item.getCantidad()));
            }

            int stockAnterior = producto.getCantidad();
            int stockNuevo = stockAnterior - item.getCantidad();
            producto.setCantidad(stockNuevo);
            producto.setEstado(calcularEstado(stockNuevo, producto.getStockMinimo()));
            productoRepository.save(producto);

            DetalleVenta detalle = new DetalleVenta(
                    producto.getCodigo(),
                    producto.getNombre(),
                    item.getCantidad(),
                    producto.getPrecioVenta()
            );
            venta.addDetalle(detalle);
            total += detalle.getSubtotal();

            movimientos.add(new MovimientoInventario(
                    opId != null ? opId + ":" + cod : null,
                    TipoMovimiento.SALIDA_POR_VENTA,
                    producto.getCodigo(),
                    producto.getNombre(),
                    item.getCantidad(),
                    stockAnterior,
                    stockNuevo,
                    responsable.getNombre(),
                    venta.getNumeroBoleta(),
                    "Venta a " + venta.getClienteNombre()
            ));
        }

        venta.setTotal(total);
        venta.setEstado("COMPLETADA");
        Venta guardada = ventaRepository.save(venta);
        movimientoRepository.saveAll(movimientos);
        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ingreso> listarIngresos() {
        return ingresoRepository.findAllByOrderByFechaDescIdDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public Ingreso obtenerIngreso(Long id) {
        return ingresoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ingreso no encontrado: " + id));
    }

    @Override
    public Ingreso registrarIngreso(CrearIngresoRequest request, Usuario responsable) {
        String opId = normalizarOperationId(request.getOperationId());
        if (opId != null) {
            Optional<Ingreso> existente = ingresoRepository.findByOperationId(opId);
            if (existente.isPresent()) {
                return existente.get();
            }
        }

        String provCod = request.getProveedorCodigo().trim().toUpperCase();
        Proveedor proveedor = proveedorRepository.findById(provCod)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado: " + provCod));

        Ingreso ingreso = new Ingreso();
        ingreso.setOperationId(opId);
        ingreso.setProveedorCodigo(proveedor.getCodigo());
        ingreso.setProveedorNombre(proveedor.getNombreComercial());
        ingreso.setNumeroReferencia((request.getNumeroReferencia() != null && !request.getNumeroReferencia().isBlank())
                ? request.getNumeroReferencia().trim()
                : "OC-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        ingreso.setFecha(LocalDateTime.now());
        ingreso.setUsuarioResponsable(responsable.getNombre());
        ingreso.setObservaciones(request.getObservaciones());

        double costoTotal = 0.0;
        List<MovimientoInventario> movimientos = new ArrayList<>();

        for (ItemIngresoRequest item : request.getItems()) {
            String cod = item.getProductoCodigo().trim().toUpperCase();
            Producto producto = productoRepository.findById(cod)
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + cod));

            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new BusinessRuleException("La cantidad ingresada debe ser mayor a 0 para: " + cod);
            }
            if (item.getCostoUnitario() == null || item.getCostoUnitario() < 0) {
                throw new BusinessRuleException("El costo unitario debe ser >= 0 para: " + cod);
            }

            int stockAnterior = producto.getCantidad();
            int stockNuevo = stockAnterior + item.getCantidad();
            producto.setCantidad(stockNuevo);
            producto.setEstado(calcularEstado(stockNuevo, producto.getStockMinimo()));
            productoRepository.save(producto);

            DetalleIngreso detalle = new DetalleIngreso(
                    producto.getCodigo(),
                    producto.getNombre(),
                    item.getCantidad(),
                    item.getCostoUnitario()
            );
            ingreso.addDetalle(detalle);
            costoTotal += detalle.getSubtotal();

            movimientos.add(new MovimientoInventario(
                    opId != null ? opId + ":" + cod : null,
                    TipoMovimiento.INGRESO_POR_COMPRA,
                    producto.getCodigo(),
                    producto.getNombre(),
                    item.getCantidad(),
                    stockAnterior,
                    stockNuevo,
                    responsable.getNombre(),
                    ingreso.getNumeroReferencia(),
                    "Compra a proveedor " + proveedor.getNombreComercial()
            ));
        }

        ingreso.setCostoTotal(costoTotal);
        Ingreso guardado = ingresoRepository.save(ingreso);
        movimientoRepository.saveAll(movimientos);
        return guardado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConsumoInterno> listarConsumos() {
        return consumoRepository.findAllByOrderByFechaDescIdDesc();
    }

    @Override
    public ConsumoInterno registrarConsumo(CrearConsumoRequest request, Usuario responsable) {
        String opId = normalizarOperationId(request.getOperationId());
        if (opId != null) {
            Optional<ConsumoInterno> existente = consumoRepository.findByOperationId(opId);
            if (existente.isPresent()) {
                return existente.get();
            }
        }

        String cod = request.getProductoCodigo().trim().toUpperCase();
        Producto producto = productoRepository.findById(cod)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + cod));

        if (request.getCantidad() == null || request.getCantidad() <= 0) {
            throw new BusinessRuleException("La cantidad consumida debe ser mayor a 0");
        }
        if (producto.getCantidad() < request.getCantidad()) {
            throw new BusinessRuleException(String.format(
                    "Stock insuficiente para consumo interno de '%s'. Disponible: %d, solicitado: %d",
                    producto.getNombre(), producto.getCantidad(), request.getCantidad()));
        }

        int stockAnterior = producto.getCantidad();
        int stockNuevo = stockAnterior - request.getCantidad();
        producto.setCantidad(stockNuevo);
        producto.setEstado(calcularEstado(stockNuevo, producto.getStockMinimo()));
        productoRepository.save(producto);

        ConsumoInterno consumo = new ConsumoInterno();
        consumo.setOperationId(opId);
        consumo.setProductoCodigo(producto.getCodigo());
        consumo.setProductoNombre(producto.getNombre());
        consumo.setCantidad(request.getCantidad());
        consumo.setMotivo(request.getMotivo().trim());
        consumo.setFecha(LocalDateTime.now());
        consumo.setUsuarioResponsable(responsable.getNombre());
        consumo.setObservaciones(request.getObservaciones());
        ConsumoInterno guardado = consumoRepository.save(consumo);

        movimientoRepository.save(new MovimientoInventario(
                opId,
                TipoMovimiento.SALIDA_POR_CONSUMO_INTERNO,
                producto.getCodigo(),
                producto.getNombre(),
                request.getCantidad(),
                stockAnterior,
                stockNuevo,
                responsable.getNombre(),
                "CONSUMO-" + guardado.getId(),
                "Consumo interno: " + consumo.getMotivo()
        ));

        return guardado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Devolucion> listarDevoluciones() {
        return devolucionRepository.findAllByOrderByFechaDescIdDesc();
    }

    @Override
    public Devolucion registrarDevolucion(CrearDevolucionRequest request, Usuario responsable) {
        String opId = normalizarOperationId(request.getOperationId());
        if (opId != null) {
            Optional<Devolucion> existente = devolucionRepository.findByOperationId(opId);
            if (existente.isPresent()) {
                return existente.get();
            }
        }

        Venta venta = ventaRepository.findById(request.getVentaId())
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada: " + request.getVentaId()));

        String cod = request.getProductoCodigo().trim().toUpperCase();
        DetalleVenta detalle = venta.getDetalles().stream()
                .filter(d -> d.getProductoCodigo().equalsIgnoreCase(cod))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("El producto " + cod + " no pertenece a la venta " + venta.getNumeroBoleta()));

        int disponibleParaDevolver = detalle.getCantidad() - detalle.getCantidadDevuelta();
        if (request.getCantidad() > disponibleParaDevolver) {
            throw new BusinessRuleException(String.format(
                    "No se puede devolver %d unidades de %s. Máximo pendiente por devolver en venta %s: %d",
                    request.getCantidad(), cod, venta.getNumeroBoleta(), disponibleParaDevolver));
        }

        detalle.setCantidadDevuelta(detalle.getCantidadDevuelta() + request.getCantidad());
        boolean todoDevuelto = venta.getDetalles().stream()
                .allMatch(d -> d.getCantidadDevuelta() >= d.getCantidad());
        venta.setEstado(todoDevuelto ? "DEVUELTA_TOTAL" : "DEVUELTA_PARCIAL");
        ventaRepository.save(venta);

        Producto producto = productoRepository.findById(cod)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + cod));

        int stockAnterior = producto.getCantidad();
        int stockNuevo = stockAnterior;
        boolean reincorporado = request.getEstadoProducto() == EstadoDevolucion.BUEN_ESTADO;
        if (reincorporado) {
            stockNuevo = stockAnterior + request.getCantidad();
            producto.setCantidad(stockNuevo);
            producto.setEstado(calcularEstado(stockNuevo, producto.getStockMinimo()));
            productoRepository.save(producto);
        }

        Devolucion devolucion = new Devolucion();
        devolucion.setOperationId(opId);
        devolucion.setVentaId(venta.getId());
        devolucion.setNumeroBoleta(venta.getNumeroBoleta());
        devolucion.setProductoCodigo(producto.getCodigo());
        devolucion.setProductoNombre(producto.getNombre());
        devolucion.setCantidad(request.getCantidad());
        devolucion.setMotivo(request.getMotivo().trim());
        devolucion.setEstadoProducto(request.getEstadoProducto());
        devolucion.setReincorporadoAlStock(reincorporado);
        devolucion.setFecha(LocalDateTime.now());
        devolucion.setUsuarioResponsable(responsable.getNombre());
        Devolucion guardada = devolucionRepository.save(devolucion);

        movimientoRepository.save(new MovimientoInventario(
                opId,
                TipoMovimiento.INGRESO_POR_DEVOLUCION,
                producto.getCodigo(),
                producto.getNombre(),
                request.getCantidad(),
                stockAnterior,
                stockNuevo,
                responsable.getNombre(),
                venta.getNumeroBoleta(),
                (reincorporado ? "Devolución buen estado (reincorporado): " : "Devolución producto dañado (no reincorporado): ")
                        + devolucion.getMotivo()
        ));

        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarMovimientos(TipoMovimiento tipo, String productoCodigo) {
        if (productoCodigo != null && !productoCodigo.isBlank()) {
            return movimientoRepository.findByProductoCodigoIgnoreCaseOrderByFechaDescIdDesc(productoCodigo.trim());
        }
        if (tipo != null) {
            return movimientoRepository.findByTipoOrderByFechaDescIdDesc(tipo);
        }
        return movimientoRepository.findAllByOrderByFechaDescIdDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReposicionProveedorGroup> obtenerReposicionAgrupadaPorProveedor() {
        List<Producto> bajos = productoRepository.findProductosBajoStock();
        List<Proveedor> proveedores = proveedorRepository.findAllByOrderByNombreComercialAsc();

        Map<String, List<Producto>> porProveedor = new LinkedHashMap<>();
        for (Producto p : bajos) {
            String key = (p.getProveedorNombre() != null && !p.getProveedorNombre().isBlank())
                    ? p.getProveedorNombre().trim()
                    : "Proveedor General";
            porProveedor.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
        }

        List<ReposicionProveedorGroup> grupos = new ArrayList<>();
        for (Map.Entry<String, List<Producto>> entry : porProveedor.entrySet()) {
            String provNombre = entry.getKey();
            Proveedor provMatch = proveedores.stream()
                    .filter(pr -> pr.getNombreComercial().equalsIgnoreCase(provNombre)
                            || entry.getValue().stream().anyMatch(prod ->
                                    prod.getProveedorCodigo() != null && prod.getProveedorCodigo().equalsIgnoreCase(pr.getCodigo())))
                    .findFirst()
                    .orElse(null);

            List<ReposicionProductoItem> items = entry.getValue().stream()
                    .map(p -> new ReposicionProductoItem(
                            p.getCodigo(),
                            p.getNombre(),
                            p.getMarca(),
                            p.getUnidadMedida(),
                            p.getCantidad(),
                            p.getStockMinimo(),
                            p.getCantidadSugeridaReposicion(),
                            p.getPrecioCompra(),
                            p.getCalculoEstadoInventario()
                    ))
                    .toList();

            grupos.add(new ReposicionProveedorGroup(
                    provMatch != null ? provMatch.getCodigo() : "PROV-GEN",
                    provMatch != null ? provMatch.getNombreComercial() : provNombre,
                    provMatch != null ? provMatch.getCorreo() : "",
                    provMatch != null ? provMatch.getTelefono() : "",
                    items
            ));
        }
        return grupos;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResumenResponse obtenerDashboardResumen() {
        List<Producto> todos = productoRepository.findAll();
        long totalProductos = todos.size();
        long stockTotal = todos.stream().mapToLong(p -> p.getCantidad() != null ? p.getCantidad() : 0).sum();
        long agotados = todos.stream().filter(p -> p.getCantidad() != null && p.getCantidad() <= 0).count();
        long bajoStock = todos.stream().filter(p -> p.getCantidad() != null && p.getStockMinimo() != null && p.getCantidad() <= p.getStockMinimo()).count();

        return new DashboardResumenResponse(
                totalProductos,
                stockTotal,
                bajoStock,
                agotados,
                ventaRepository.findTop5ByOrderByFechaDescIdDesc(),
                ingresoRepository.findTop5ByOrderByFechaDescIdDesc(),
                movimientoRepository.findTop10ByOrderByFechaDescIdDesc()
        );
    }

    private String normalizarOperationId(String opId) {
        return (opId == null || opId.isBlank()) ? null : opId.trim();
    }

    private String calcularEstado(int cantidad, int stockMinimo) {
        if (cantidad <= 0) return "AGOTADO";
        if (cantidad <= stockMinimo) return "BAJO_STOCK";
        return "DISPONIBLE";
    }
}
