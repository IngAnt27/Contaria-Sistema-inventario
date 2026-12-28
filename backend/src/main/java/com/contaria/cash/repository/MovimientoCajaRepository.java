package com.contaria.cash.repository;

import com.contaria.cash.entity.MovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Long> {

    @Query("SELECT COALESCE(SUM(m.monto), 0) FROM MovimientoCaja m WHERE m.turnoCaja.id = :turnoId AND m.tipo = :tipo")
    BigDecimal sumByTurnoAndTipo(@Param("turnoId") Long turnoId, @Param("tipo") String tipo);
}
