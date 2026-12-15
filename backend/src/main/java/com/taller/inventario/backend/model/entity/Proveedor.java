package com.taller.inventario.backend.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "proveedores")
public class Proveedor {

    @Id
    @Column(length = 50)
    private String codigo;

    @Column(name = "nombre_comercial", nullable = false, length = 150)
    private String nombreComercial;

    @Column(nullable = false, length = 120)
    private String correo;

    @Column(length = 30)
    private String telefono;

    @Column(name = "categorias_asociadas", length = 300)
    private String categoriasAsociadas;

    @Column(nullable = false)
    private boolean activo = true;

    public Proveedor() {
    }

    public Proveedor(String codigo, String nombreComercial, String correo, String telefono, String categoriasAsociadas, boolean activo) {
        this.codigo = codigo;
        this.nombreComercial = nombreComercial;
        this.correo = correo;
        this.telefono = telefono;
        this.categoriasAsociadas = categoriasAsociadas;
        this.activo = activo;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombreComercial() { return nombreComercial; }
    public void setNombreComercial(String nombreComercial) { this.nombreComercial = nombreComercial; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCategoriasAsociadas() { return categoriasAsociadas; }
    public void setCategoriasAsociadas(String categoriasAsociadas) { this.categoriasAsociadas = categoriasAsociadas; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
