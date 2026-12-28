package com.contaria.pos.repository;

import com.contaria.pos.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("""
        SELECT v FROM Venta v
        JOIN FETCH v.cliente
        JOIN FETCH v.usuario
        WHERE v.sucursal.id = :sucursalId
        ORDER BY v.creadoEn DESC, v.id DESC
        """)
    List<Venta> findBySucursalIdOrderByFechaDesc(@Param("sucursalId") Long sucursalId);
}
