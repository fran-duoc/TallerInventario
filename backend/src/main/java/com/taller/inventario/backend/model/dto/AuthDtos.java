package com.taller.inventario.backend.model.dto;

import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class AuthDtos {

    public static class LoginRequest {
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        private String correo;

        @NotBlank(message = "La contraseña es obligatoria")
        private String password;

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegistroRequest {
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        private String correo;

        @NotBlank(message = "El nombre es obligatorio")
        private String nombre;

        private String telefono;

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        private String password;

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RecuperarPasswordRequest {
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        private String correo;

        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 6, message = "La nueva contraseña debe tener al menos 6 caracteres")
        private String nuevaPassword;

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getNuevaPassword() { return nuevaPassword; }
        public void setNuevaPassword(String nuevaPassword) { this.nuevaPassword = nuevaPassword; }
    }

    public static class ActualizarPerfilRequest {
        @NotBlank(message = "El nombre es obligatorio")
        private String nombre;

        private String telefono;

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        private String correo;

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
    }

    public static class CambiarPasswordRequest {
        @NotBlank(message = "La contraseña actual es obligatoria")
        private String passwordActual;

        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 6, message = "La nueva contraseña debe tener al menos 6 caracteres")
        private String nuevaPassword;

        public String getPasswordActual() { return passwordActual; }
        public void setPasswordActual(String passwordActual) { this.passwordActual = passwordActual; }
        public String getNuevaPassword() { return nuevaPassword; }
        public void setNuevaPassword(String nuevaPassword) { this.nuevaPassword = nuevaPassword; }
    }

    public static class UsuarioDto {
        private Long id;
        private String correo;
        private String nombre;
        private String telefono;
        private RolUsuario rol;
        private Set<String> permisos;
        private boolean activo;

        public static UsuarioDto fromEntity(Usuario u) {
            UsuarioDto dto = new UsuarioDto();
            dto.setId(u.getId());
            dto.setCorreo(u.getCorreo());
            dto.setNombre(u.getNombre());
            dto.setTelefono(u.getTelefono());
            dto.setRol(u.getRol());
            dto.setPermisos(u.getPermisosSet());
            dto.setActivo(u.isActivo());
            return dto;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
        public RolUsuario getRol() { return rol; }
        public void setRol(RolUsuario rol) { this.rol = rol; }
        public Set<String> getPermisos() { return permisos; }
        public void setPermisos(Set<String> permisos) { this.permisos = permisos; }
        public boolean isActivo() { return activo; }
        public void setActivo(boolean activo) { this.activo = activo; }
    }

    public static class AuthResponse {
        private String token;
        private UsuarioDto usuario;

        public AuthResponse() {}
        public AuthResponse(String token, UsuarioDto usuario) {
            this.token = token;
            this.usuario = usuario;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public UsuarioDto getUsuario() { return usuario; }
        public void setUsuario(UsuarioDto usuario) { this.usuario = usuario; }
    }
}
