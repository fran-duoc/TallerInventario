package com.taller.inventario.backend.service;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.model.dto.OperacionesDtos.*;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.EstadoDevolucion;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.*;
import com.taller.inventario.backend.service.impl.OperacionesServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OperacionesServiceTest {

    @Mock private ProductoRepository productoRepository;
    @Mock private ProveedorRepository proveedorRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private VentaRepository ventaRepository;
    @Mock private IngresoRepository ingresoRepository;
    @Mock private ConsumoInternoRepository consumoRepository;
    @Mock private DevolucionRepository devolucionRepository;
    @Mock private MovimientoInventarioRepository movimientoRepository;

    @InjectMocks
    private OperacionesServiceImpl service;

    private Producto producto;
    private Proveedor proveedor;
    private Usuario responsable;

    @BeforeEach
    void setUp() {
        producto = new Producto("REP-01", "Aceite 5W30", "Castrol", "Aceites", "Bidón",
                20, 5, 15000.0, 25000.0, "Zona A", "E1", "R1", "Castrol Chile", "DISPONIBLE");
        proveedor = new Proveedor("PROV-1", "Castrol Chile", "pedidos@castrol.cl", "123", "Aceites", true);
        responsable = new Usuario("admin@taller.cl", "Admin", "", "hash", RolUsuario.ADMINISTRADOR, true);
    }

    @Test
    void flujoCompletoStock_EjemploEvaluacion_Da24Unidades() {
        // Stock inicial = 20
        when(productoRepository.findById("REP-01")).thenReturn(Optional.of(producto));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(proveedorRepository.findById("PROV-1")).thenReturn(Optional.of(proveedor));
        when(ingresoRepository.save(any(Ingreso.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(100L);
            return v;
        });
        when(consumoRepository.save(any(ConsumoInterno.class))).thenAnswer(inv -> {
            ConsumoInterno c = inv.getArgument(0);
            c.setId(200L);
            return c;
        });
        when(devolucionRepository.save(any(Devolucion.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Compra a proveedor: +10 => 30
        CrearIngresoRequest ingresoReq = new CrearIngresoRequest();
        ingresoReq.setProveedorCodigo("PROV-1");
        ItemIngresoRequest itemIng = new ItemIngresoRequest();
        itemIng.setProductoCodigo("REP-01");
        itemIng.setCantidad(10);
        itemIng.setCostoUnitario(15000.0);
        ingresoReq.setItems(List.of(itemIng));
        service.registrarIngreso(ingresoReq, responsable);
        assertEquals(30, producto.getCantidad());

        // 2. Venta: -5 => 25
        CrearVentaRequest ventaReq = new CrearVentaRequest();
        ventaReq.setEsMostrador(true);
        ItemVentaRequest itemVen = new ItemVentaRequest();
        itemVen.setProductoCodigo("REP-01");
        itemVen.setCantidad(5);
        ventaReq.setItems(List.of(itemVen));
        Venta venta = service.registrarVenta(ventaReq, responsable);
        assertEquals(25, producto.getCantidad());
        assertEquals(125000.0, venta.getTotal());

        // 3. Consumo interno: -2 => 23
        CrearConsumoRequest consumoReq = new CrearConsumoRequest();
        consumoReq.setProductoCodigo("REP-01");
        consumoReq.setCantidad(2);
        consumoReq.setMotivo("Mantención vehículo taller");
        service.registrarConsumo(consumoReq, responsable);
        assertEquals(23, producto.getCantidad());

        // 4. Devolución en buen estado: +1 => 24
        when(ventaRepository.findById(100L)).thenReturn(Optional.of(venta));
        CrearDevolucionRequest devReq = new CrearDevolucionRequest();
        devReq.setVentaId(100L);
        devReq.setProductoCodigo("REP-01");
        devReq.setCantidad(1);
        devReq.setMotivo("Cliente cambió de medida");
        devReq.setEstadoProducto(EstadoDevolucion.BUEN_ESTADO);
        Devolucion dev = service.registrarDevolucion(devReq, responsable);

        assertTrue(dev.isReincorporadoAlStock());
        assertEquals(24, producto.getCantidad());
    }

    @Test
    void ventaMayorAlStock_LanzaExcepcionYNoDescuenta() {
        when(productoRepository.findById("REP-01")).thenReturn(Optional.of(producto));
        CrearVentaRequest req = new CrearVentaRequest();
        ItemVentaRequest item = new ItemVentaRequest();
        item.setProductoCodigo("REP-01");
        item.setCantidad(25);
        req.setItems(List.of(item));

        assertThrows(BusinessRuleException.class, () -> service.registrarVenta(req, responsable));
        assertEquals(20, producto.getCantidad());
    }

    @Test
    void devolucionDanada_NoReincorporaStock() {
        Venta venta = new Venta();
        venta.setId(5L);
        venta.setNumeroBoleta("BOL-5");
        venta.addDetalle(new DetalleVenta("REP-01", "Aceite 5W30", 3, 25000.0));

        when(ventaRepository.findById(5L)).thenReturn(Optional.of(venta));
        when(productoRepository.findById("REP-01")).thenReturn(Optional.of(producto));
        when(devolucionRepository.save(any(Devolucion.class))).thenAnswer(inv -> inv.getArgument(0));

        CrearDevolucionRequest req = new CrearDevolucionRequest();
        req.setVentaId(5L);
        req.setProductoCodigo("REP-01");
        req.setCantidad(2);
        req.setMotivo("Envase roto");
        req.setEstadoProducto(EstadoDevolucion.DANADO);

        Devolucion dev = service.registrarDevolucion(req, responsable);
        assertFalse(dev.isReincorporadoAlStock());
        assertEquals(20, producto.getCantidad());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void devolucionSuperiorALoVendido_LanzaExcepcion() {
        Venta venta = new Venta();
        venta.setId(5L);
        venta.setNumeroBoleta("BOL-5");
        DetalleVenta det = new DetalleVenta("REP-01", "Aceite 5W30", 3, 25000.0);
        det.setCantidadDevuelta(2);
        venta.addDetalle(det);

        when(ventaRepository.findById(5L)).thenReturn(Optional.of(venta));

        CrearDevolucionRequest req = new CrearDevolucionRequest();
        req.setVentaId(5L);
        req.setProductoCodigo("REP-01");
        req.setCantidad(2); // solo quedaba 1 por devolver
        req.setMotivo("Error");
        req.setEstadoProducto(EstadoDevolucion.BUEN_ESTADO);

        assertThrows(BusinessRuleException.class, () -> service.registrarDevolucion(req, responsable));
    }

    @Test
    void ventaIdempotente_MismoOperationId_NoDuplicaDescuento() {
        Venta existente = new Venta();
        existente.setId(77L);
        existente.setOperationId("OP-DUP-1");
        when(ventaRepository.findByOperationId("OP-DUP-1")).thenReturn(Optional.of(existente));

        CrearVentaRequest req = new CrearVentaRequest();
        req.setOperationId("OP-DUP-1");
        ItemVentaRequest item = new ItemVentaRequest();
        item.setProductoCodigo("REP-01");
        item.setCantidad(5);
        req.setItems(List.of(item));

        Venta res = service.registrarVenta(req, responsable);
        assertEquals(77L, res.getId());
        verify(productoRepository, never()).save(any());
    }
}
