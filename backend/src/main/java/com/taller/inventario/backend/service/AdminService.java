package com.taller.inventario.backend.service;

import com.taller.inventario.backend.model.dto.AdminDtos.*;
import com.taller.inventario.backend.model.dto.AuthDtos.UsuarioDto;
import com.taller.inventario.backend.model.entity.ConfiguracionSistema;

import java.util.List;

public interface AdminService {
    List<UsuarioDto> listarUsuarios();
    UsuarioDto crearUsuario(CrearUsuarioAdminRequest request);
    UsuarioDto actualizarRolYPermisos(Long usuarioId, ActualizarRolPermisosRequest request);
    UsuarioDto actualizarEstadoUsuario(Long usuarioId, boolean activo);
    CatalogoRolesPermisosResponse obtenerCatalogoRolesPermisos();
    List<ConfiguracionSistema> listarConfiguraciones();
    ConfiguracionSistema actualizarConfiguracion(String clave, ActualizarConfiguracionRequest request);
}
