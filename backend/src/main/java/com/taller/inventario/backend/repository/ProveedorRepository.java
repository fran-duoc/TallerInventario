package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, String> {
    List<Proveedor> findByActivoTrueOrderByNombreComercialAsc();
    List<Proveedor> findAllByOrderByNombreComercialAsc();
}
