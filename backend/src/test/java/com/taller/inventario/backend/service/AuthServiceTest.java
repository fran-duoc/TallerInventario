package com.taller.inventario.backend.service;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.exception.UnauthorizedException;
import com.taller.inventario.backend.model.dto.AuthDtos.*;
import com.taller.inventario.backend.model.entity.SesionToken;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.SesionTokenRepository;
import com.taller.inventario.backend.repository.UsuarioRepository;
import com.taller.inventario.backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SesionTokenRepository sesionTokenRepository;

    @InjectMocks
    private AuthServiceImpl authService;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void login_Exitoso() {
        Usuario user = new Usuario("admin@taller.cl", "Admin", "123", encoder.encode("Admin123!"), RolUsuario.ADMINISTRADOR, true);
        user.setId(1L);
        when(usuarioRepository.findByCorreoIgnoreCase("admin@taller.cl")).thenReturn(Optional.of(user));
        when(sesionTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@taller.cl");
        req.setPassword("Admin123!");

        AuthResponse res = authService.login(req);
        assertNotNull(res.getToken());
        assertEquals(RolUsuario.ADMINISTRADOR, res.getUsuario().getRol());
    }

    @Test
    void login_PasswordIncorrecta_LanzaUnauthorized() {
        Usuario user = new Usuario("admin@taller.cl", "Admin", "123", encoder.encode("Admin123!"), RolUsuario.ADMINISTRADOR, true);
        when(usuarioRepository.findByCorreoIgnoreCase("admin@taller.cl")).thenReturn(Optional.of(user));

        LoginRequest req = new LoginRequest();
        req.setCorreo("admin@taller.cl");
        req.setPassword("mala");

        assertThrows(UnauthorizedException.class, () -> authService.login(req));
    }

    @Test
    void registrarCliente_CreaConHashBCryptYRolCliente() {
        when(usuarioRepository.existsByCorreoIgnoreCase("nuevo@correo.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(sesionTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RegistroRequest req = new RegistroRequest();
        req.setCorreo("nuevo@correo.cl");
        req.setNombre("Cliente Nuevo");
        req.setPassword("Clave123!");

        AuthResponse res = authService.registrarCliente(req);
        assertEquals(RolUsuario.CLIENTE, res.getUsuario().getRol());
        verify(usuarioRepository).save(argThat(u -> !u.getPasswordHash().equals("Clave123!") && u.getPasswordHash().startsWith("$2")));
    }

    @Test
    void cambiarPassword_ActualIncorrecta_LanzaExcepcion() {
        Usuario user = new Usuario("u@taller.cl", "User", "", encoder.encode("Correcta1"), RolUsuario.VENDEDOR, true);
        CambiarPasswordRequest req = new CambiarPasswordRequest();
        req.setPasswordActual("Equivocada");
        req.setNuevaPassword("Nueva123!");

        assertThrows(BusinessRuleException.class, () -> authService.cambiarPassword(user, req));
    }

    @Test
    void validarToken_Expirado_LanzaUnauthorized() {
        SesionToken st = new SesionToken("tok", 1L, LocalDateTime.now().minusDays(10), LocalDateTime.now().minusDays(1), true);
        when(sesionTokenRepository.findByTokenAndActivoTrue("tok")).thenReturn(Optional.of(st));

        assertThrows(UnauthorizedException.class, () -> authService.validarToken("tok"));
    }
}
