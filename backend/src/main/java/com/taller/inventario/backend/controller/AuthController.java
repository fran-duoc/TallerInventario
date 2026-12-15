package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.AuthDtos.*;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.security.AuthInterceptor;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/registro")
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrarCliente(request));
    }

    @PostMapping("/recuperar-password")
    public ResponseEntity<Map<String, String>> recuperarPassword(
            @Valid @RequestBody RecuperarPasswordRequest request) {
        authService.recuperarPassword(request);
        return ResponseEntity.ok(Map.of("message", "Contraseña restablecida correctamente"));
    }

    @PostMapping("/logout")
    @RequirePermission
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7).trim());
        }
        return ResponseEntity.ok(Map.of("message", "Sesión cerrada correctamente"));
    }

    @GetMapping("/perfil")
    @RequirePermission
    public ResponseEntity<UsuarioDto> obtenerPerfil(HttpServletRequest request) {
        Usuario usuario = (Usuario) request.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.ok(authService.obtenerPerfil(usuario));
    }

    @PutMapping("/perfil")
    @RequirePermission(Permiso.PERFIL_EDITAR)
    public ResponseEntity<UsuarioDto> actualizarPerfil(
            HttpServletRequest httpRequest,
            @Valid @RequestBody ActualizarPerfilRequest request) {
        Usuario usuario = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.ok(authService.actualizarPerfil(usuario, request));
    }

    @PutMapping("/cambiar-password")
    @RequirePermission(Permiso.PERFIL_EDITAR)
    public ResponseEntity<Map<String, String>> cambiarPassword(
            HttpServletRequest httpRequest,
            @Valid @RequestBody CambiarPasswordRequest request) {
        Usuario usuario = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        authService.cambiarPassword(usuario, request);
        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada correctamente"));
    }
}
