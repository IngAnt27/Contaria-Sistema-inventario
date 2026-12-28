package com.contaria.purchases.repository;

import com.contaria.purchases.entity.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    @Query("""
        SELECT c FROM Compra c
        JOIN FETCH c.proveedor
        JOIN FETCH c.usuario
        WHERE c.sucursal.id = :sucursalId
        ORDER BY c.fechaCompra DESC, c.id DESC
        """)
    List<Compra> findBySucursalIdOrderByFechaDesc(@Param("sucursalId") Long sucursalId);
}
