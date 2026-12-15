package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.AdminDtos.*;
import com.taller.inventario.backend.model.dto.AuthDtos.UsuarioDto;
import com.taller.inventario.backend.model.entity.ConfiguracionSistema;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/usuarios")
    @RequirePermission(Permiso.ADMIN_USUARIOS)
    public ResponseEntity<List<UsuarioDto>> listarUsuarios() {
        return ResponseEntity.ok(adminService.listarUsuarios());
    }

    @PostMapping("/usuarios")
    @RequirePermission(Permiso.ADMIN_USUARIOS)
    public ResponseEntity<UsuarioDto> crearUsuario(@Valid @RequestBody CrearUsuarioAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.crearUsuario(request));
    }

    @PutMapping("/usuarios/{id}/rol-permisos")
    @RequirePermission(Permiso.ADMIN_USUARIOS)
    public ResponseEntity<UsuarioDto> actualizarRolYPermisos(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarRolPermisosRequest request) {
        return ResponseEntity.ok(adminService.actualizarRolYPermisos(id, request));
    }

    @PutMapping("/usuarios/{id}/estado")
    @RequirePermission(Permiso.ADMIN_USUARIOS)
    public ResponseEntity<UsuarioDto> actualizarEstado(
            @PathVariable Long id,
            @RequestBody ActualizarEstadoUsuarioRequest request) {
        return ResponseEntity.ok(adminService.actualizarEstadoUsuario(id, request.isActivo()));
    }

    @GetMapping("/roles-permisos")
    @RequirePermission(Permiso.ADMIN_USUARIOS)
    public ResponseEntity<CatalogoRolesPermisosResponse> catalogoRolesPermisos() {
        return ResponseEntity.ok(adminService.obtenerCatalogoRolesPermisos());
    }

    @GetMapping("/configuracion")
    @RequirePermission(Permiso.ADMIN_CONFIG)
    public ResponseEntity<List<ConfiguracionSistema>> listarConfiguraciones() {
        return ResponseEntity.ok(adminService.listarConfiguraciones());
    }

    @PutMapping("/configuracion/{clave}")
    @RequirePermission(Permiso.ADMIN_CONFIG)
    public ResponseEntity<ConfiguracionSistema> actualizarConfiguracion(
            @PathVariable String clave,
            @Valid @RequestBody ActualizarConfiguracionRequest request) {
        return ResponseEntity.ok(adminService.actualizarConfiguracion(clave, request));
    }
}
