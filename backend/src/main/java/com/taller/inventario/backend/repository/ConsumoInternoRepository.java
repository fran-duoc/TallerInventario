package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.ConsumoInterno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConsumoInternoRepository extends JpaRepository<ConsumoInterno, Long> {
    Optional<ConsumoInterno> findByOperationId(String operationId);
    List<ConsumoInterno> findAllByOrderByFechaDescIdDesc();
}
