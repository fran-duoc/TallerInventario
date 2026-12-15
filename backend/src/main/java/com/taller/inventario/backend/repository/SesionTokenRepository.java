package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.SesionToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SesionTokenRepository extends JpaRepository<SesionToken, String> {
    Optional<SesionToken> findByTokenAndActivoTrue(String token);
}
