package com.contaria.inventory.repository;

import com.contaria.inventory.entity.InventarioSaldo;
import com.contaria.inventory.entity.InventarioSaldoId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InventarioSaldoRepository extends JpaRepository<InventarioSaldo, InventarioSaldoId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM InventarioSaldo s WHERE s.id.sucursalId = :sucursalId AND s.id.productoId = :productoId")
    Optional<InventarioSaldo> findForUpdate(@Param("sucursalId") Long sucursalId, @Param("productoId") Long productoId);

    @Query("""
        SELECT s FROM InventarioSaldo s
        JOIN FETCH s.producto p
        JOIN FETCH p.unidadBase
        WHERE s.id.sucursalId = :sucursalId
          AND p.activo = true
        ORDER BY p.nombre ASC
        """)
    List<InventarioSaldo> findBySucursalIdActivos(@Param("sucursalId") Long sucursalId);

    @Query("SELECT COALESCE(SUM(s.stockActual), 0) FROM InventarioSaldo s WHERE s.id.productoId = :productoId")
    BigDecimal sumStockTotalByProductoId(@Param("productoId") Long productoId);
}
