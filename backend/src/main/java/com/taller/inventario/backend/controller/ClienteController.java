package com.taller.inventario.backend.controller;

import com.taller.inventario.backend.model.dto.CatalogosDtos.ClienteRequest;
import com.taller.inventario.backend.model.entity.Cliente;
import com.taller.inventario.backend.model.entity.Venta;
import com.taller.inventario.backend.model.enums.Permiso;
import com.taller.inventario.backend.security.RequirePermission;
import com.taller.inventario.backend.service.CatalogosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@CrossOrigin(origins = "*")
public class ClienteController {

    private final CatalogosService catalogosService;

    public ClienteController(CatalogosService catalogosService) {
        this.catalogosService = catalogosService;
    }

    @GetMapping
    @RequirePermission(Permiso.CLIENTES_VER)
    public ResponseEntity<List<Cliente>> listar(@RequestParam(required = false) String query) {
        return ResponseEntity.ok(catalogosService.listarClientes(query));
    }

    @GetMapping("/{id}")
    @RequirePermission(Permiso.CLIENTES_VER)
    public ResponseEntity<Cliente> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(catalogosService.obtenerCliente(id));
    }

    @PostMapping
    @RequirePermission(Permiso.CLIENTES_GESTIONAR)
    public ResponseEntity<Cliente> crear(@Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogosService.crearCliente(request));
    }

    @PutMapping("/{id}")
    @RequirePermission(Permiso.CLIENTES_GESTIONAR)
    public ResponseEntity<Cliente> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(catalogosService.actualizarCliente(id, request));
    }

    @GetMapping("/{id}/ventas")
    @RequirePermission(Permiso.CLIENTES_VER)
    public ResponseEntity<List<Venta>> ventasDeCliente(@PathVariable Long id) {
        return ResponseEntity.ok(catalogosService.obtenerVentasDeCliente(id));
    }
}
