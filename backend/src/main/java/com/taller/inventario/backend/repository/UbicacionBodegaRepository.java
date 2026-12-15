package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.UbicacionBodega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UbicacionBodegaRepository extends JpaRepository<UbicacionBodega, String> {
    List<UbicacionBodega> findAllByOrderByZonaAscEstanteAscRepisaAsc();
}
