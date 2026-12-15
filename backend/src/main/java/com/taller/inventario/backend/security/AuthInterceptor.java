package com.taller.inventario.backend.security;

import com.taller.inventario.backend.exception.ForbiddenException;
import com.taller.inventario.backend.exception.UnauthorizedException;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USUARIO = "AUTH_USUARIO";

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequirePermission annotation = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (annotation == null) {
            annotation = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (annotation == null) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new UnauthorizedException("Token de autenticación requerido");
        }
        String token = header.substring(7).trim();
        Usuario usuario = authService.validarToken(token);
        request.setAttribute(ATTR_USUARIO, usuario);

        Permiso[] requeridos = annotation.value();
        if (requeridos.length > 0) {
            boolean autorizado = annotation.anyOf()
                    ? Arrays.stream(requeridos).anyMatch(usuario::tienePermiso)
                    : Arrays.stream(requeridos).allMatch(usuario::tienePermiso);

            if (!autorizado) {
                throw new ForbiddenException("No tienes permisos suficientes para esta operación");
            }
        }
        return true;
    }
}
