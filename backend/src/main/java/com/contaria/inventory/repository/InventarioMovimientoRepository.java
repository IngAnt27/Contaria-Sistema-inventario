package com.contaria.inventory.repository;

import com.contaria.inventory.entity.InventarioMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InventarioMovimientoRepository extends JpaRepository<InventarioMovimiento, Long> {

    @Query("""
        SELECT m FROM InventarioMovimiento m
        JOIN FETCH m.usuario
        WHERE m.sucursal.id = :sucursalId
          AND m.producto.id = :productoId
        ORDER BY m.creadoEn DESC, m.id DESC
        """)
    List<InventarioMovimiento> findKardex(@Param("sucursalId") Long sucursalId, @Param("productoId") Long productoId);
}
