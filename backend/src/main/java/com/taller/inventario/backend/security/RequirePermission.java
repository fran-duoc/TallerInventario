package com.taller.inventario.backend.security;

import com.taller.inventario.backend.model.enums.Permiso;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca un endpoint con los permisos requeridos para ejecutarlo.
 * Si value está vacío, solo exige que el usuario esté autenticado.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {
    Permiso[] value() default {};
    boolean anyOf() default false;
}
