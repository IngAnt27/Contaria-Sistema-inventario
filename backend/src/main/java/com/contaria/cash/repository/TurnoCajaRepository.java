package com.contaria.cash.repository;

import com.contaria.cash.entity.TurnoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface TurnoCajaRepository extends JpaRepository<TurnoCaja, Long> {

    Optional<TurnoCaja> findByCajaIdAndEstado(Long cajaId, String estado);

    @Query(value = """
        SELECT COALESCE(SUM(vp.monto), 0)
        FROM venta_pagos vp
        JOIN ventas v ON v.id = vp.venta_id
        WHERE v.turno_caja_id = :turnoId
          AND v.estado = 'COMPLETADA'
          AND vp.metodo = 'EFECTIVO'
        """, nativeQuery = true)
    BigDecimal sumEfectivoNetoVentasCompletadas(@Param("turnoId") Long turnoId);
}
