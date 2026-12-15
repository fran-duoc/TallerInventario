package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.Devolucion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {
    Optional<Devolucion> findByOperationId(String operationId);
    List<Devolucion> findAllByOrderByFechaDescIdDesc();
    List<Devolucion> findByVentaIdOrderByFechaDescIdDesc(Long ventaId);
}
