package com.contaria.parties.repository;

import com.contaria.parties.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByIdAndActivoTrue(Long id);

    @Query("""
        SELECT c FROM Cliente c
        LEFT JOIN FETCH c.listaPrecio
        WHERE c.activo = true
          AND (:q IS NULL OR :q = ''
               OR LOWER(c.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.nit) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY c.nombre ASC
        """)
    List<Cliente> buscarActivos(@Param("q") String q);
}
