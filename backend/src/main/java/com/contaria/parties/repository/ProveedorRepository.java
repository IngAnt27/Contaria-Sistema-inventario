package com.contaria.parties.repository;

import com.contaria.parties.entity.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    Optional<Proveedor> findByIdAndActivoTrue(Long id);

    @Query("""
        SELECT p FROM Proveedor p
        WHERE p.activo = true
          AND (:q IS NULL OR :q = ''
               OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(p.nit, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY p.nombre ASC
        """)
    List<Proveedor> buscarActivos(@Param("q") String q);
}
