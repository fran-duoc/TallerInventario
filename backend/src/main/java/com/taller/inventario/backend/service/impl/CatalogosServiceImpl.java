package com.taller.inventario.backend.service.impl;

import com.taller.inventario.backend.exception.BusinessRuleException;
import com.taller.inventario.backend.exception.ResourceNotFoundException;
import com.taller.inventario.backend.model.dto.CatalogosDtos.*;
import com.taller.inventario.backend.model.dto.ProductoResponseDto;
import com.taller.inventario.backend.model.entity.*;
import com.taller.inventario.backend.model.enums.TipoMovimiento;
import com.taller.inventario.backend.repository.*;
import com.taller.inventario.backend.service.CatalogosService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CatalogosServiceImpl implements CatalogosService {

    private final ProveedorRepository proveedorRepository;
    private final ClienteRepository clienteRepository;
    private final UbicacionBodegaRepository ubicacionRepository;
    private final ProductoRepository productoRepository;
    private final VentaRepository ventaRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public CatalogosServiceImpl(ProveedorRepository proveedorRepository,
                                ClienteRepository clienteRepository,
                                UbicacionBodegaRepository ubicacionRepository,
                                ProductoRepository productoRepository,
                                VentaRepository ventaRepository,
                                MovimientoInventarioRepository movimientoRepository) {
        this.proveedorRepository = proveedorRepository;
        this.clienteRepository = clienteRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.productoRepository = productoRepository;
        this.ventaRepository = ventaRepository;
        this.movimientoRepository = movimientoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Proveedor> listarProveedores(boolean soloActivos) {
        return soloActivos
                ? proveedorRepository.findByActivoTrueOrderByNombreComercialAsc()
                : proveedorRepository.findAllByOrderByNombreComercialAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public Proveedor obtenerProveedor(String codigo) {
        return proveedorRepository.findById(codigo.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado: " + codigo));
    }

    @Override
    public Proveedor crearProveedor(ProveedorRequest request) {
        String codigo = request.getCodigo().trim().toUpperCase();
        if (proveedorRepository.existsById(codigo)) {
            throw new BusinessRuleException("Ya existe un proveedor con código: " + codigo);
        }
        Proveedor proveedor = new Proveedor(
                codigo,
                request.getNombreComercial().trim(),
                request.getCorreo().trim(),
                request.getTelefono() != null ? request.getTelefono().trim() : "",
                request.getCategoriasAsociadas() != null ? request.getCategoriasAsociadas().trim() : "",
                request.isActivo()
        );
        return proveedorRepository.save(proveedor);
    }

    @Override
    public Proveedor actualizarProveedor(String codigo, ProveedorRequest request) {
        Proveedor existente = obtenerProveedor(codigo);
        existente.setNombreComercial(request.getNombreComercial().trim());
        existente.setCorreo(request.getCorreo().trim());
        existente.setTelefono(request.getTelefono() != null ? request.getTelefono().trim() : "");
        existente.setCategoriasAsociadas(request.getCategoriasAsociadas() != null ? request.getCategoriasAsociadas().trim() : "");
        existente.setActivo(request.isActivo());
        return proveedorRepository.save(existente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDto> obtenerProductosDeProveedor(String codigo) {
        Proveedor proveedor = obtenerProveedor(codigo);
        List<Producto> porCodigo = productoRepository.findByProveedorCodigoIgnoreCaseOrderByNombreAsc(proveedor.getCodigo());
        if (!porCodigo.isEmpty()) {
            return porCodigo.stream().map(ProductoResponseDto::fromEntity).toList();
        }
        return productoRepository.findByProveedorNombreIgnoreCaseOrderByNombreAsc(proveedor.getNombreComercial())
                .stream().map(ProductoResponseDto::fromEntity).toList();
    }

    @Override
    public ProductoResponseDto asociarProductoAProveedor(String proveedorCodigo, String productoCodigo) {
        Proveedor proveedor = obtenerProveedor(proveedorCodigo);
        Producto producto = productoRepository.findById(productoCodigo.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + productoCodigo));
        producto.setProveedorCodigo(proveedor.getCodigo());
        producto.setProveedorNombre(proveedor.getNombreComercial());
        return ProductoResponseDto.fromEntity(productoRepository.save(producto));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cliente> listarClientes(String query) {
        if (query == null || query.isBlank()) {
            return clienteRepository.findAllByOrderByNombreAsc();
        }
        return clienteRepository.searchClientes(query.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente obtenerCliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + id));
    }

    @Override
    public Cliente crearCliente(ClienteRequest request) {
        Cliente cliente = new Cliente(
                request.getRutODni() != null ? request.getRutODni().trim() : "",
                request.getNombre().trim(),
                request.getCorreo() != null ? request.getCorreo().trim() : "",
                request.getTelefono() != null ? request.getTelefono().trim() : "",
                request.getDireccion() != null ? request.getDireccion().trim() : ""
        );
        cliente.setActivo(request.isActivo());
        return clienteRepository.save(cliente);
    }

    @Override
    public Cliente actualizarCliente(Long id, ClienteRequest request) {
        Cliente existente = obtenerCliente(id);
        existente.setRutODni(request.getRutODni() != null ? request.getRutODni().trim() : "");
        existente.setNombre(request.getNombre().trim());
        existente.setCorreo(request.getCorreo() != null ? request.getCorreo().trim() : "");
        existente.setTelefono(request.getTelefono() != null ? request.getTelefono().trim() : "");
        existente.setDireccion(request.getDireccion() != null ? request.getDireccion().trim() : "");
        existente.setActivo(request.isActivo());
        return clienteRepository.save(existente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venta> obtenerVentasDeCliente(Long id) {
        obtenerCliente(id);
        return ventaRepository.findByClienteIdOrderByFechaDescIdDesc(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UbicacionBodega> listarUbicaciones() {
        return ubicacionRepository.findAllByOrderByZonaAscEstanteAscRepisaAsc();
    }

    @Override
    public UbicacionBodega crearUbicacion(UbicacionRequest request) {
        String codigo = request.getCodigo().trim().toUpperCase();
        if (ubicacionRepository.existsById(codigo)) {
            throw new BusinessRuleException("Ya existe una ubicación con código: " + codigo);
        }
        UbicacionBodega u = new UbicacionBodega(
                codigo,
                request.getZona().trim(),
                request.getEstante().trim(),
                request.getRepisa().trim(),
                request.getDescripcion() != null ? request.getDescripcion().trim() : "",
                request.isActiva()
        );
        return ubicacionRepository.save(u);
    }

    @Override
    public UbicacionBodega actualizarUbicacion(String codigo, UbicacionRequest request) {
        UbicacionBodega u = ubicacionRepository.findById(codigo.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Ubicación no encontrada: " + codigo));
        u.setZona(request.getZona().trim());
        u.setEstante(request.getEstante().trim());
        u.setRepisa(request.getRepisa().trim());
        u.setDescripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : "");
        u.setActiva(request.isActiva());
        return ubicacionRepository.save(u);
    }

    @Override
    public ProductoResponseDto asignarUbicacionAProducto(AsignarUbicacionRequest request, Usuario responsable) {
        String cod = request.getProductoCodigo().trim().toUpperCase();
        Producto producto = productoRepository.findById(cod)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + cod));

        String ubicacionAnterior = String.format("%s / %s / %s",
                producto.getUbicacionZona(), producto.getUbicacionEstante(), producto.getUbicacionRepisa());

        producto.setUbicacionZona(request.getZona().trim());
        producto.setUbicacionEstante(request.getEstante().trim());
        producto.setUbicacionRepisa(request.getRepisa().trim());
        Producto guardado = productoRepository.save(producto);

        String nuevaUbicacion = String.format("%s / %s / %s",
                guardado.getUbicacionZona(), guardado.getUbicacionEstante(), guardado.getUbicacionRepisa());

        String codUbicacion = (request.getZona().trim() + "-" + request.getEstante().trim() + "-" + request.getRepisa().trim())
                .toUpperCase().replaceAll("[^A-Z0-9-]+", "-");
        if (codUbicacion.length() > 55) codUbicacion = codUbicacion.substring(0, 55);
        if (!ubicacionRepository.existsById(codUbicacion)) {
            ubicacionRepository.save(new UbicacionBodega(
                    codUbicacion,
                    guardado.getUbicacionZona(),
                    guardado.getUbicacionEstante(),
                    guardado.getUbicacionRepisa(),
                    "Ubicación registrada desde bodega",
                    true
            ));
        }

        MovimientoInventario mov = new MovimientoInventario(
                null,
                TipoMovimiento.AJUSTE_DE_INVENTARIO,
                guardado.getCodigo(),
                guardado.getNombre(),
                0,
                guardado.getCantidad(),
                guardado.getCantidad(),
                responsable != null ? responsable.getNombre() : "Sistema",
                "REUBICACION",
                "Cambio ubicación: " + ubicacionAnterior + " -> " + nuevaUbicacion +
                        (request.getObservaciones() != null && !request.getObservaciones().isBlank()
                                ? " (" + request.getObservaciones().trim() + ")" : "")
        );
        movimientoRepository.save(mov);

        return ProductoResponseDto.fromEntity(guardado);
    }
}
