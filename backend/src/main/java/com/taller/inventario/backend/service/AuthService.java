package com.taller.inventario.backend.service;

import com.taller.inventario.backend.model.dto.AuthDtos.*;
import com.taller.inventario.backend.model.entity.Usuario;

public interface AuthService {
    AuthResponse login(LoginRequest request);
    AuthResponse registrarCliente(RegistroRequest request);
    void recuperarPassword(RecuperarPasswordRequest request);
    void logout(String token);
    Usuario validarToken(String token);
    UsuarioDto obtenerPerfil(Usuario usuario);
    UsuarioDto actualizarPerfil(Usuario usuario, ActualizarPerfilRequest request);
    void cambiarPassword(Usuario usuario, CambiarPasswordRequest request);
}
