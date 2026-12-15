package com.taller.inventario.backend.service.impl;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.exception.UnauthorizedException;
import com.taller.inventario.backend.model.dto.AuthDtos.*;
import com.taller.inventario.backend.model.entity.SesionToken;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.SesionTokenRepository;
import com.taller.inventario.backend.repository.UsuarioRepository;
import com.taller.inventario.backend.service.AuthService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final SesionTokenRepository sesionTokenRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(UsuarioRepository usuarioRepository, SesionTokenRepository sesionTokenRepository) {
        this.usuarioRepository = usuarioRepository;
        this.sesionTokenRepository = sesionTokenRepository;
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String correo = request.getCorreo().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new UnauthorizedException("Credenciales inválidas"));

        if (!usuario.isActivo()) {
            throw new UnauthorizedException("La cuenta se encuentra desactivada");
        }
        if (!passwordEncoder.matches(request.getPassword(), usuario.getPasswordHash())) {
            throw new UnauthorizedException("Credenciales inválidas");
        }

        String token = UUID.randomUUID().toString();
        SesionToken sesion = new SesionToken(
                token,
                usuario.getId(),
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(7),
                true
        );
        sesionTokenRepository.save(sesion);

        return new AuthResponse(token, UsuarioDto.fromEntity(usuario));
    }

    @Override
    public AuthResponse registrarCliente(RegistroRequest request) {
        String correo = request.getCorreo().trim().toLowerCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new BusinessRuleException("Ya existe una cuenta registrada con el correo: " + correo);
        }

        Usuario nuevo = new Usuario(
                correo,
                request.getNombre().trim(),
                request.getTelefono() != null ? request.getTelefono().trim() : "",
                passwordEncoder.encode(request.getPassword()),
                RolUsuario.CLIENTE,
                true
        );
        Usuario guardado = usuarioRepository.save(nuevo);

        String token = UUID.randomUUID().toString();
        sesionTokenRepository.save(new SesionToken(
                token,
                guardado.getId(),
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(7),
                true
        ));
        return new AuthResponse(token, UsuarioDto.fromEntity(guardado));
    }

    @Override
    public void recuperarPassword(RecuperarPasswordRequest request) {
        String correo = request.getCorreo().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new BusinessRuleException("No existe una cuenta asociada al correo: " + correo));
        usuario.setPasswordHash(passwordEncoder.encode(request.getNuevaPassword()));
        usuarioRepository.save(usuario);
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isBlank()) return;
        sesionTokenRepository.findByTokenAndActivoTrue(token).ifPresent(s -> {
            s.setActivo(false);
            sesionTokenRepository.save(s);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario validarToken(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Token inválido");
        }
        SesionToken sesion = sesionTokenRepository.findByTokenAndActivoTrue(token)
                .orElseThrow(() -> new UnauthorizedException("Sesión expirada o inválida"));

        if (sesion.getExpiraEn().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("La sesión ha expirado");
        }

        Usuario usuario = usuarioRepository.findById(sesion.getUsuarioId())
                .orElseThrow(() -> new UnauthorizedException("Usuario no encontrado"));

        if (!usuario.isActivo()) {
            throw new UnauthorizedException("Usuario inactivo");
        }
        return usuario;
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioDto obtenerPerfil(Usuario usuario) {
        return UsuarioDto.fromEntity(usuario);
    }

    @Override
    public UsuarioDto actualizarPerfil(Usuario usuario, ActualizarPerfilRequest request) {
        String nuevoCorreo = request.getCorreo().trim().toLowerCase();
        if (!nuevoCorreo.equalsIgnoreCase(usuario.getCorreo()) && usuarioRepository.existsByCorreoIgnoreCase(nuevoCorreo)) {
            throw new BusinessRuleException("El correo ya está en uso por otra cuenta");
        }
        usuario.setNombre(request.getNombre().trim());
        usuario.setTelefono(request.getTelefono() != null ? request.getTelefono().trim() : "");
        usuario.setCorreo(nuevoCorreo);
        return UsuarioDto.fromEntity(usuarioRepository.save(usuario));
    }

    @Override
    public void cambiarPassword(Usuario usuario, CambiarPasswordRequest request) {
        if (!passwordEncoder.matches(request.getPasswordActual(), usuario.getPasswordHash())) {
            throw new BusinessRuleException("La contraseña actual es incorrecta");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.getNuevaPassword()));
        usuarioRepository.save(usuario);
    }
}
