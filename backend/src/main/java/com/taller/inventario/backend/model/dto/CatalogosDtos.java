package com.taller.inventario.backend.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class CatalogosDtos {

    public static class ProveedorRequest {
        @NotBlank(message = "El código del proveedor es obligatorio")
        private String codigo;

        @NotBlank(message = "El nombre comercial es obligatorio")
        private String nombreComercial;

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo del proveedor no es válido")
        private String correo;

        private String telefono;
        private String categoriasAsociadas;
        private boolean activo = true;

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

    public static class ClienteRequest {
        private String rutODni;

        @NotBlank(message = "El nombre del cliente es obligatorio")
        private String nombre;

        @Email(message = "El correo del cliente no es válido")
        private String correo;

        private String telefono;
        private String direccion;
        private boolean activo = true;

        public String getRutODni() { return rutODni; }
        public void setRutODni(String rutODni) { this.rutODni = rutODni; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
        public String getDireccion() { return direccion; }
        public void setDireccion(String direccion) { this.direccion = direccion; }
        public boolean isActivo() { return activo; }
        public void setActivo(boolean activo) { this.activo = activo; }
    }

    public static class UbicacionRequest {
        @NotBlank(message = "El código de ubicación es obligatorio")
        private String codigo;

        @NotBlank(message = "La zona es obligatoria")
        private String zona;

        @NotBlank(message = "El estante es obligatorio")
        private String estante;

        @NotBlank(message = "La repisa es obligatoria")
        private String repisa;

        private String descripcion;
        private boolean activa = true;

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

    public static class AsignarUbicacionRequest {
        @NotBlank(message = "El código de producto es obligatorio")
        private String productoCodigo;

        @NotBlank(message = "La zona es obligatoria")
        private String zona;

        @NotBlank(message = "El estante es obligatorio")
        private String estante;

        @NotBlank(message = "La repisa es obligatoria")
        private String repisa;

        private String observaciones;

        public String getProductoCodigo() { return productoCodigo; }
        public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }
        public String getZona() { return zona; }
        public void setZona(String zona) { this.zona = zona; }
        public String getEstante() { return estante; }
        public void setEstante(String estante) { this.estante = estante; }
        public String getRepisa() { return repisa; }
        public void setRepisa(String repisa) { this.repisa = repisa; }
        public String getObservaciones() { return observaciones; }
        public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    }
}
