package com.taller.inventario.backend.model.enums;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

public enum RolUsuario {
    ADMINISTRADOR(EnumSet.allOf(Permiso.class)),
    CLIENTE(EnumSet.of(
            Permiso.PRODUCTOS_VER,
            Permiso.VENTAS_CREAR,
            Permiso.VENTAS_VER_PROPIAS,
            Permiso.PERFIL_EDITAR
    )),
    VENDEDOR(EnumSet.of(
            Permiso.PRODUCTOS_VER,
            Permiso.UBICACIONES_VER,
            Permiso.VENTAS_VER,
            Permiso.VENTAS_CREAR,
            Permiso.CLIENTES_VER,
            Permiso.CLIENTES_GESTIONAR,
            Permiso.PERFIL_EDITAR
    )),
    ENCARGADO_DE_BODEGA(EnumSet.of(
            Permiso.PRODUCTOS_VER,
            Permiso.PRODUCTOS_GESTIONAR,
            Permiso.INGRESOS_VER,
            Permiso.INGRESOS_CREAR,
            Permiso.CONSUMOS_VER,
            Permiso.CONSUMOS_CREAR,
            Permiso.DEVOLUCIONES_VER,
            Permiso.DEVOLUCIONES_CREAR,
            Permiso.UBICACIONES_VER,
            Permiso.UBICACIONES_GESTIONAR,
            Permiso.REPOSICION_VER,
            Permiso.REPOSICION_SOLICITAR,
            Permiso.PROVEEDORES_VER,
            Permiso.PROVEEDORES_GESTIONAR,
            Permiso.MOVIMIENTOS_VER,
            Permiso.PERFIL_EDITAR
    ));

    private final Set<Permiso> permisosPorDefecto;

    RolUsuario(Set<Permiso> permisosPorDefecto) {
        this.permisosPorDefecto = permisosPorDefecto;
    }

    public Set<Permiso> getPermisosPorDefecto() {
        return EnumSet.copyOf(permisosPorDefecto);
    }

    public String getPermisosPorDefectoCsv() {
        return permisosPorDefecto.stream()
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }
}
