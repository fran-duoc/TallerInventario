package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.CatalogosDtos.ProveedorRequest;
import com.taller.inventario.backend.model.dto.ProductoResponseDto;
import com.taller.inventario.backend.model.entity.Proveedor;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.CatalogosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@CrossOrigin(origins = "*")
public class ProveedorController {

    private final CatalogosService catalogosService;

    public ProveedorController(CatalogosService catalogosService) {
        this.catalogosService = catalogosService;
    }

    @GetMapping
    @RequirePermission(value = {Permiso.PROVEEDORES_VER, Permiso.PRODUCTOS_VER}, anyOf = true)
    public ResponseEntity<List<Proveedor>> listar(
            @RequestParam(defaultValue = "false") boolean soloActivos) {
        return ResponseEntity.ok(catalogosService.listarProveedores(soloActivos));
    }

    @GetMapping("/{codigo}")
    @RequirePermission(Permiso.PROVEEDORES_VER)
    public ResponseEntity<Proveedor> obtener(@PathVariable String codigo) {
        return ResponseEntity.ok(catalogosService.obtenerProveedor(codigo));
    }

    @PostMapping
    @RequirePermission(Permiso.PROVEEDORES_GESTIONAR)
    public ResponseEntity<Proveedor> crear(@Valid @RequestBody ProveedorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogosService.crearProveedor(request));
    }

    @PutMapping("/{codigo}")
    @RequirePermission(Permiso.PROVEEDORES_GESTIONAR)
    public ResponseEntity<Proveedor> actualizar(
            @PathVariable String codigo,
            @Valid @RequestBody ProveedorRequest request) {
        return ResponseEntity.ok(catalogosService.actualizarProveedor(codigo, request));
    }

    @GetMapping("/{codigo}/productos")
    @RequirePermission(value = {Permiso.PROVEEDORES_VER, Permiso.PRODUCTOS_VER}, anyOf = true)
    public ResponseEntity<List<ProductoResponseDto>> productosDeProveedor(@PathVariable String codigo) {
        return ResponseEntity.ok(catalogosService.obtenerProductosDeProveedor(codigo));
    }

    @PostMapping("/{codigo}/productos/{productoCodigo}")
    @RequirePermission(Permiso.PROVEEDORES_GESTIONAR)
    public ResponseEntity<ProductoResponseDto> asociarProducto(
            @PathVariable String codigo,
            @PathVariable String productoCodigo) {
        return ResponseEntity.ok(catalogosService.asociarProductoAProveedor(codigo, productoCodigo));
    }
}
