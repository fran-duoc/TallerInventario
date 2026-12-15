package com.taller.inventario.backend.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ubicaciones_bodega")
public class UbicacionBodega {

    @Id
    @Column(length = 60)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String zona;

    @Column(nullable = false, length = 100)
    private String estante;

    @Column(nullable = false, length = 100)
    private String repisa;

    @Column(length = 200)
    private String descripcion;

    @Column(nullable = false)
    private boolean activa = true;

    public UbicacionBodega() {
    }

    public UbicacionBodega(String codigo, String zona, String estante, String repisa, String descripcion, boolean activa) {
        this.codigo = codigo;
        this.zona = zona;
        this.estante = estante;
        this.repisa = repisa;
        this.descripcion = descripcion;
        this.activa = activa;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public String getEstante() { return estante; }
    public void setEstante(String estante) { this.estante = estante; }

    public String getRepisa() { return repisa; }
    public void setRepisa(String repisa) { this.repisa = repisa; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
