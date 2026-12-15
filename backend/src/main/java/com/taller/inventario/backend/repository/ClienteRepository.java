package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    List<Cliente> findAllByOrderByNombreAsc();

    @Query("SELECT c FROM Cliente c WHERE LOWER(c.nombre) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(c.rutODni) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(c.correo) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY c.nombre ASC")
    List<Cliente> searchClientes(@Param("q") String query);
}
