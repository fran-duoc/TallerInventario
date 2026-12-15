package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.CatalogosDtos.AsignarUbicacionRequest;
import com.taller.inventario.backend.model.dto.CatalogosDtos.UbicacionRequest;
import com.taller.inventario.backend.model.dto.ProductoResponseDto;
import com.taller.inventario.backend.model.entity.UbicacionBodega;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.security.AuthInterceptor;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.CatalogosService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ubicaciones")
@CrossOrigin(origins = "*")
public class UbicacionController {

    private final CatalogosService catalogosService;

    public UbicacionController(CatalogosService catalogosService) {
        this.catalogosService = catalogosService;
    }

    @GetMapping
    @RequirePermission(Permiso.UBICACIONES_VER)
    public ResponseEntity<List<UbicacionBodega>> listar() {
        return ResponseEntity.ok(catalogosService.listarUbicaciones());
    }

    @PostMapping
    @RequirePermission(Permiso.UBICACIONES_GESTIONAR)
    public ResponseEntity<UbicacionBodega> crear(@Valid @RequestBody UbicacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogosService.crearUbicacion(request));
    }

    @PutMapping("/{codigo}")
    @RequirePermission(Permiso.UBICACIONES_GESTIONAR)
    public ResponseEntity<UbicacionBodega> actualizar(
            @PathVariable String codigo,
            @Valid @RequestBody UbicacionRequest request) {
        return ResponseEntity.ok(catalogosService.actualizarUbicacion(codigo, request));
    }

    @PostMapping("/asignar")
    @RequirePermission(Permiso.UBICACIONES_GESTIONAR)
    public ResponseEntity<ProductoResponseDto> asignarAProducto(
            HttpServletRequest httpRequest,
            @Valid @RequestBody AsignarUbicacionRequest request) {
        Usuario responsable = (Usuario) httpRequest.getAttribute(AuthInterceptor.ATTR_USUARIO);
        return ResponseEntity.ok(catalogosService.asignarUbicacionAProducto(request, responsable));
    }
}
