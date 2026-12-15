package com.taller.inventario.backend.model.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ingresos")
public class Ingreso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_id", unique = true, length = 80)
    private String operationId;

    @Column(name = "numero_referencia", length = 80)
    private String numeroReferencia;

    @Column(name = "proveedor_codigo", nullable = false, length = 50)
    private String proveedorCodigo;

    @Column(name = "proveedor_nombre", nullable = false, length = 150)
    private String proveedorNombre;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "usuario_responsable", nullable = false, length = 120)
    private String usuarioResponsable;

    @Column(name = "costo_total", nullable = false)
    private Double costoTotal = 0.0;

    @Column(length = 300)
    private String observaciones;

    @OneToMany(mappedBy = "ingreso", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleIngreso> detalles = new ArrayList<>();

    public Ingreso() {
    }

    public void addDetalle(DetalleIngreso detalle) {
        detalles.add(detalle);
        detalle.setIngreso(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationId() { return operationId; }
    public void setOperationId(String operationId) { this.operationId = operationId; }

    public String getNumeroReferencia() { return numeroReferencia; }
    public void setNumeroReferencia(String numeroReferencia) { this.numeroReferencia = numeroReferencia; }

    public String getProveedorCodigo() { return proveedorCodigo; }
    public void setProveedorCodigo(String proveedorCodigo) { this.proveedorCodigo = proveedorCodigo; }

    public String getProveedorNombre() { return proveedorNombre; }
    public void setProveedorNombre(String proveedorNombre) { this.proveedorNombre = proveedorNombre; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getUsuarioResponsable() { return usuarioResponsable; }
    public void setUsuarioResponsable(String usuarioResponsable) { this.usuarioResponsable = usuarioResponsable; }

    public Double getCostoTotal() { return costoTotal; }
    public void setCostoTotal(Double costoTotal) { this.costoTotal = costoTotal; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public List<DetalleIngreso> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleIngreso> detalles) { this.detalles = detalles; }
}
