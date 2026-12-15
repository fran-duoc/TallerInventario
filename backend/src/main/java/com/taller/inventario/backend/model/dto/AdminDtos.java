package com.taller.inventario.backend.model.dto;

import com.taller.inventario.backend.model.enums.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

public class AdminDtos {

    public static class CrearUsuarioAdminRequest {
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo inválido")
        private String correo;

        @NotBlank(message = "El nombre es obligatorio")
        private String nombre;

        private String telefono;

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        private String password;

        @NotNull(message = "El rol es obligatorio")
        private RolUsuario rol;

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public RolUsuario getRol() { return rol; }
        public void setRol(RolUsuario rol) { this.rol = rol; }
    }

    public static class ActualizarRolPermisosRequest {
        @NotNull(message = "El rol es obligatorio")
        private RolUsuario rol;
        private Set<String> permisos;

        public RolUsuario getRol() { return rol; }
        public void setRol(RolUsuario rol) { this.rol = rol; }
        public Set<String> getPermisos() { return permisos; }
        public void setPermisos(Set<String> permisos) { this.permisos = permisos; }
    }

    public static class ActualizarEstadoUsuarioRequest {
        private boolean activo;
        public boolean isActivo() { return activo; }
        public void setActivo(boolean activo) { this.activo = activo; }
    }

    public static class ActualizarConfiguracionRequest {
        @NotBlank(message = "El valor es obligatorio")
        private String valor;
        private String descripcion;

        public String getValor() { return valor; }
        public void setValor(String valor) { this.valor = valor; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    }

    public static class CatalogoRolesPermisosResponse {
        private List<String> roles;
        private List<String> permisosDisponibles;

        public CatalogoRolesPermisosResponse(List<String> roles, List<String> permisosDisponibles) {
            this.roles = roles;
            this.permisosDisponibles = permisosDisponibles;
        }

        public List<String> getRoles() { return roles; }
        public List<String> getPermisosDisponibles() { return permisosDisponibles; }
    }
}
