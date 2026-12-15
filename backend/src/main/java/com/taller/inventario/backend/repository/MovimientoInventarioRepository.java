package com.taller.inventario.backend.repository;

import com.taller.inventario.backend.model.entity.MovimientoInventario;
import com.taller.inventario.backend.model.enums.TipoMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    List<MovimientoInventario> findAllByOrderByFechaDescIdDesc();
    List<MovimientoInventario> findByTipoOrderByFechaDescIdDesc(TipoMovimiento tipo);
    List<MovimientoInventario> findByProductoCodigoIgnoreCaseOrderByFechaDescIdDesc(String productoCodigo);
    List<MovimientoInventario> findTop10ByOrderByFechaDescIdDesc();
}
