package com.contaria.catalog.repository;

import com.contaria.catalog.entity.Producto;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByIdAndActivoTrue(Long id);

    @Query("""
        SELECT p FROM Producto p
        WHERE p.activo = true
          AND (:categoriaId IS NULL OR p.categoria.id = :categoriaId)
          AND (:q IS NULL OR :q = ''
               OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY p.nombre ASC
        """)
    List<Producto> buscarActivos(@Param("q") String q, @Param("categoriaId") Long categoriaId);

    @Query("""
        SELECT p FROM Producto p
        WHERE p.activo = true
          AND (LOWER(p.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY p.nombre ASC
        """)
    List<Producto> buscarParaPos(@Param("q") String q, Pageable pageable);
}
