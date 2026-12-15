package com.taller.inventario.backend.service;

import com.taller.inventario.backend.model.dto.CatalogosDtos.*;
import com.taller.inventario.backend.model.dto.ProductoResponseDto;
import com.taller.inventario.backend.model.entity.Cliente;
import com.taller.inventario.backend.model.entity.Proveedor;
import com.taller.inventario.backend.model.entity.UbicacionBodega;
import com.taller.inventario.backend.model.entity.Usuario;
import com.taller.inventario.backend.model.entity.Venta;

import java.util.List;

public interface CatalogosService {
    // Proveedores
    List<Proveedor> listarProveedores(boolean soloActivos);
    Proveedor obtenerProveedor(String codigo);
    Proveedor crearProveedor(ProveedorRequest request);
    Proveedor actualizarProveedor(String codigo, ProveedorRequest request);
    List<ProductoResponseDto> obtenerProductosDeProveedor(String codigo);
    ProductoResponseDto asociarProductoAProveedor(String proveedorCodigo, String productoCodigo);

    // Clientes
    List<Cliente> listarClientes(String query);
    Cliente obtenerCliente(Long id);
    Cliente crearCliente(ClienteRequest request);
    Cliente actualizarCliente(Long id, ClienteRequest request);
    List<Venta> obtenerVentasDeCliente(Long id);

    // Ubicaciones en Bodega
    List<UbicacionBodega> listarUbicaciones();
    UbicacionBodega crearUbicacion(UbicacionRequest request);
    UbicacionBodega actualizarUbicacion(String codigo, UbicacionRequest request);
    ProductoResponseDto asignarUbicacionAProducto(AsignarUbicacionRequest request, Usuario responsable);
}
