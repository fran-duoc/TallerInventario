package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    Optional<Venta> findByOperationId(String operationId);
    List<Venta> findAllByOrderByFechaDescIdDesc();
    List<Venta> findByClienteIdOrderByFechaDescIdDesc(Long clienteId);
    List<Venta> findByVendedorCorreoIgnoreCaseOrderByFechaDescIdDesc(String vendedorCorreo);
    List<Venta> findTop5ByOrderByFechaDescIdDesc();
}
