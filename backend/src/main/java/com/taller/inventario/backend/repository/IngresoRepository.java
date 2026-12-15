package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.Ingreso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IngresoRepository extends JpaRepository<Ingreso, Long> {
    Optional<Ingreso> findByOperationId(String operationId);
    List<Ingreso> findAllByOrderByFechaDescIdDesc();
    List<Ingreso> findTop5ByOrderByFechaDescIdDesc();
}
