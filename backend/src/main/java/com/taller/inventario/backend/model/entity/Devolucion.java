package com.taller.inventario.backend.model.entity;

import com.taller.inventario.backend.model.enums.EstadoDevolucion;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "devoluciones")
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_id", unique = true, length = 80)
    private String operationId;

    @Column(name = "venta_id", nullable = false)
    private Long ventaId;

    @Column(name = "numero_boleta", nullable = false, length = 50)
    private String numeroBoleta;

    @Column(name = "producto_codigo", nullable = false, length = 50)
    private String productoCodigo;

    @Column(name = "producto_nombre", nullable = false, length = 150)
    private String productoNombre;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false, length = 250)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_producto", nullable = false, length = 30)
    private EstadoDevolucion estadoProducto;

    @Column(name = "reincorporado_al_stock", nullable = false)
    private boolean reincorporadoAlStock;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "usuario_responsable", nullable = false, length = 120)
    private String usuarioResponsable;

    public Devolucion() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationId() { return operationId; }
    public void setOperationId(String operationId) { this.operationId = operationId; }

    public Long getVentaId() { return ventaId; }
    public void setVentaId(Long ventaId) { this.ventaId = ventaId; }

    public String getNumeroBoleta() { return numeroBoleta; }
    public void setNumeroBoleta(String numeroBoleta) { this.numeroBoleta = numeroBoleta; }

    public String getProductoCodigo() { return productoCodigo; }
    public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }

    public String getProductoNombre() { return productoNombre; }
    public void setProductoNombre(String productoNombre) { this.productoNombre = productoNombre; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public EstadoDevolucion getEstadoProducto() { return estadoProducto; }
    public void setEstadoProducto(EstadoDevolucion estadoProducto) { this.estadoProducto = estadoProducto; }

    public boolean isReincorporadoAlStock() { return reincorporadoAlStock; }
    public void setReincorporadoAlStock(boolean reincorporadoAlStock) { this.reincorporadoAlStock = reincorporadoAlStock; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getUsuarioResponsable() { return usuarioResponsable; }
    public void setUsuarioResponsable(String usuarioResponsable) { this.usuarioResponsable = usuarioResponsable; }
}
