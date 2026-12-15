package com.taller.inventario.backend.model.entity;

import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.model.enums.RolUsuario;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 30)
    private String telefono;

    @Column(name = "password_hash", nullable = false, length = 120)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private RolUsuario rol;

    @Column(length = 1000)
    private String permisos;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public Usuario() {
    }

    public Usuario(String correo, String nombre, String telefono, String passwordHash, RolUsuario rol, boolean activo) {
        this.correo = correo;
        this.nombre = nombre;
        this.telefono = telefono;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.permisos = rol.getPermisosPorDefectoCsv();
        this.activo = activo;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Set<String> getPermisosSet() {
        if (permisos == null || permisos.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(permisos.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public boolean tienePermiso(Permiso permiso) {
        if (rol == RolUsuario.ADMINISTRADOR && (permisos == null || permisos.isBlank())) {
            return true;
        }
        return getPermisosSet().contains(permiso.name());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public RolUsuario getRol() { return rol; }
    public void setRol(RolUsuario rol) { this.rol = rol; }

    public String getPermisos() { return permisos; }
    public void setPermisos(String permisos) { this.permisos = permisos; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
