package com.taller.inventario.backend.service.impl;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.exception.ResourceNotFoundException;
import com.taller.inventario.backend.model.dto.AdminDtos.*;
import com.taller.inventario.backend.model.dto.AuthDtos.UsuarioDto;
import com.taller.inventario.backend.model.entity.ConfiguracionSistema;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.model.enums.RolUsuario;
import com.taller.inventario.backend.repository.ConfiguracionSistemaRepository;
import com.taller.inventario.backend.repository.UsuarioRepository;
import com.taller.inventario.backend.service.AdminService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminServiceImpl implements AdminService {

    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionSistemaRepository configRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminServiceImpl(UsuarioRepository usuarioRepository,
                            ConfiguracionSistemaRepository configRepository) {
        this.usuarioRepository = usuarioRepository;
        this.configRepository = configRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDto> listarUsuarios() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public UsuarioDto crearUsuario(CrearUsuarioAdminRequest request) {
        String correo = request.getCorreo().trim().toLowerCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new BusinessRuleException("Ya existe un usuario con el correo: " + correo);
        }
        Usuario usuario = new Usuario(
                correo,
                request.getNombre().trim(),
                request.getTelefono() != null ? request.getTelefono().trim() : "",
                passwordEncoder.encode(request.getPassword()),
                request.getRol(),
                true
        );
        return UsuarioDto.fromEntity(usuarioRepository.save(usuario));
    }

    @Override
    public UsuarioDto actualizarRolYPermisos(Long usuarioId, ActualizarRolPermisosRequest request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + usuarioId));

        usuario.setRol(request.getRol());
        if (request.getPermisos() != null && !request.getPermisos().isEmpty()) {
            String csv = request.getPermisos().stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .sorted()
                    .collect(Collectors.joining(","));
            usuario.setPermisos(csv);
        } else {
            usuario.setPermisos(request.getRol().getPermisosPorDefectoCsv());
        }
        return UsuarioDto.fromEntity(usuarioRepository.save(usuario));
    }

    @Override
    public UsuarioDto actualizarEstadoUsuario(Long usuarioId, boolean activo) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + usuarioId));
        usuario.setActivo(activo);
        return UsuarioDto.fromEntity(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogoRolesPermisosResponse obtenerCatalogoRolesPermisos() {
        List<String> roles = Arrays.stream(RolUsuario.values()).map(Enum::name).toList();
        List<String> permisos = Arrays.stream(Permiso.values()).map(Enum::name).toList();
        return new CatalogoRolesPermisosResponse(roles, permisos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfiguracionSistema> listarConfiguraciones() {
        return configRepository.findAll();
    }

    @Override
    public ConfiguracionSistema actualizarConfiguracion(String clave, ActualizarConfiguracionRequest request) {
        ConfiguracionSistema config = configRepository.findById(clave)
                .orElse(new ConfiguracionSistema(clave, request.getValor().trim(), request.getDescripcion()));
        config.setValor(request.getValor().trim());
        if (request.getDescripcion() != null) {
            config.setDescripcion(request.getDescripcion().trim());
        }
        return configRepository.save(config);
    }
}
