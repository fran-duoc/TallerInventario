package com.taller.inventario.backend.model.dto;

import com.taller.inventario.backend.model.entity.Ingreso;
import com.taller.inventario.backend.model.entity.MovimientoInventario;
import com.taller.inventario.backend.model.entity.Venta;
import com.taller.inventario.backend.model.enums.EstadoDevolucion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

public class OperacionesDtos {

    public static class ItemVentaRequest {
        @NotBlank(message = "El código del producto es obligatorio")
        private String productoCodigo;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor que 0")
        private Integer cantidad;

        public String getProductoCodigo() { return productoCodigo; }
        public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    }

    public static class CrearVentaRequest {
        private String operationId;
        private Long clienteId;
        private String clienteNombre;
        private boolean esMostrador = true;
        private String observaciones;

        @NotEmpty(message = "Debe incluir al menos un producto en la venta")
        @Valid
        private List<ItemVentaRequest> items;

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }
        public Long getClienteId() { return clienteId; }
        public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
        public String getClienteNombre() { return clienteNombre; }
        public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
        public boolean isEsMostrador() { return esMostrador; }
        public void setEsMostrador(boolean esMostrador) { this.esMostrador = esMostrador; }
        public String getObservaciones() { return observaciones; }
        public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
        public List<ItemVentaRequest> getItems() { return items; }
        public void setItems(List<ItemVentaRequest> items) { this.items = items; }
    }

    public static class ItemIngresoRequest {
        @NotBlank(message = "El código del producto es obligatorio")
        private String productoCodigo;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor que 0")
        private Integer cantidad;

        @NotNull(message = "El costo unitario es obligatorio")
        @PositiveOrZero(message = "El costo unitario debe ser >= 0")
        private Double costoUnitario;

        public String getProductoCodigo() { return productoCodigo; }
        public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
        public Double getCostoUnitario() { return costoUnitario; }
        public void setCostoUnitario(Double costoUnitario) { this.costoUnitario = costoUnitario; }
    }

    public static class CrearIngresoRequest {
        private String operationId;

        @NotBlank(message = "El código del proveedor es obligatorio")
        private String proveedorCodigo;

        private String numeroReferencia;
        private String observaciones;

        @NotEmpty(message = "Debe incluir al menos un producto en el ingreso")
        @Valid
        private List<ItemIngresoRequest> items;

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }
        public String getProveedorCodigo() { return proveedorCodigo; }
        public void setProveedorCodigo(String proveedorCodigo) { this.proveedorCodigo = proveedorCodigo; }
        public String getNumeroReferencia() { return numeroReferencia; }
        public void setNumeroReferencia(String numeroReferencia) { this.numeroReferencia = numeroReferencia; }
        public String getObservaciones() { return observaciones; }
        public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
        public List<ItemIngresoRequest> getItems() { return items; }
        public void setItems(List<ItemIngresoRequest> items) { this.items = items; }
    }

    public static class CrearConsumoRequest {
        private String operationId;

        @NotBlank(message = "El código del producto es obligatorio")
        private String productoCodigo;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor que 0")
        private Integer cantidad;

        @NotBlank(message = "El motivo del consumo es obligatorio")
        private String motivo;

        private String observaciones;

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }
        public String getProductoCodigo() { return productoCodigo; }
        public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
        public String getMotivo() { return motivo; }
        public void setMotivo(String motivo) { this.motivo = motivo; }
        public String getObservaciones() { return observaciones; }
        public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    }

    public static class CrearDevolucionRequest {
        private String operationId;

        @NotNull(message = "El ID de la venta es obligatorio")
        private Long ventaId;

        @NotBlank(message = "El código del producto es obligatorio")
        private String productoCodigo;

        @NotNull(message = "La cantidad devuelta es obligatoria")
        @Min(value = 1, message = "La cantidad devuelta debe ser mayor que 0")
        private Integer cantidad;

        @NotBlank(message = "El motivo de la devolución es obligatorio")
        private String motivo;

        @NotNull(message = "El estado del producto es obligatorio")
        private EstadoDevolucion estadoProducto;

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }
        public Long getVentaId() { return ventaId; }
        public void setVentaId(Long ventaId) { this.ventaId = ventaId; }
        public String getProductoCodigo() { return productoCodigo; }
        public void setProductoCodigo(String productoCodigo) { this.productoCodigo = productoCodigo; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
        public String getMotivo() { return motivo; }
        public void setMotivo(String motivo) { this.motivo = motivo; }
        public EstadoDevolucion getEstadoProducto() { return estadoProducto; }
        public void setEstadoProducto(EstadoDevolucion estadoProducto) { this.estadoProducto = estadoProducto; }
    }

    public static class ReposicionProductoItem {
        private String codigo;
        private String nombre;
        private String marca;
        private String unidadMedida;
        private Integer cantidadActual;
        private Integer stockMinimo;
        private Integer cantidadSugerida;
        private Double precioCompra;
        private String estado;

        public ReposicionProductoItem(String codigo, String nombre, String marca, String unidadMedida,
                                      Integer cantidadActual, Integer stockMinimo, Integer cantidadSugerida,
                                      Double precioCompra, String estado) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.marca = marca;
            this.unidadMedida = unidadMedida;
            this.cantidadActual = cantidadActual;
            this.stockMinimo = stockMinimo;
            this.cantidadSugerida = cantidadSugerida;
            this.precioCompra = precioCompra;
            this.estado = estado;
        }

        public String getCodigo() { return codigo; }
        public String getNombre() { return nombre; }
        public String getMarca() { return marca; }
        public String getUnidadMedida() { return unidadMedida; }
        public Integer getCantidadActual() { return cantidadActual; }
        public Integer getStockMinimo() { return stockMinimo; }
        public Integer getCantidadSugerida() { return cantidadSugerida; }
        public Double getPrecioCompra() { return precioCompra; }
        public String getEstado() { return estado; }
    }

    public static class ReposicionProveedorGroup {
        private String proveedorCodigo;
        private String proveedorNombre;
        private String proveedorCorreo;
        private String proveedorTelefono;
        private List<ReposicionProductoItem> productos;

        public ReposicionProveedorGroup(String proveedorCodigo, String proveedorNombre, String proveedorCorreo,
                                        String proveedorTelefono, List<ReposicionProductoItem> productos) {
            this.proveedorCodigo = proveedorCodigo;
            this.proveedorNombre = proveedorNombre;
            this.proveedorCorreo = proveedorCorreo;
            this.proveedorTelefono = proveedorTelefono;
            this.productos = productos;
        }

        public String getProveedorCodigo() { return proveedorCodigo; }
        public String getProveedorNombre() { return proveedorNombre; }
        public String getProveedorCorreo() { return proveedorCorreo; }
        public String getProveedorTelefono() { return proveedorTelefono; }
        public List<ReposicionProductoItem> getProductos() { return productos; }
    }

    public static class DashboardResumenResponse {
        private long totalProductos;
        private long stockTotalUnidades;
        private long productosBajoStock;
        private long productosAgotados;
        private List<Venta> ultimasVentas;
        private List<Ingreso> ultimosIngresos;
        private List<MovimientoInventario> movimientosRecientes;

        public DashboardResumenResponse(long totalProductos, long stockTotalUnidades,
                                        long productosBajoStock, long productosAgotados,
                                        List<Venta> ultimasVentas, List<Ingreso> ultimosIngresos,
                                        List<MovimientoInventario> movimientosRecientes) {
            this.totalProductos = totalProductos;
            this.stockTotalUnidades = stockTotalUnidades;
            this.productosBajoStock = productosBajoStock;
            this.productosAgotados = productosAgotados;
            this.ultimasVentas = ultimasVentas;
            this.ultimosIngresos = ultimosIngresos;
            this.movimientosRecientes = movimientosRecientes;
        }

        public long getTotalProductos() { return totalProductos; }
        public long getStockTotalUnidades() { return stockTotalUnidades; }
        public long getProductosBajoStock() { return productosBajoStock; }
        public long getProductosAgotados() { return productosAgotados; }
        public List<Venta> getUltimasVentas() { return ultimasVentas; }
        public List<Ingreso> getUltimosIngresos() { return ultimosIngresos; }
        public List<MovimientoInventario> getMovimientosRecientes() { return movimientosRecientes; }
    }
}
