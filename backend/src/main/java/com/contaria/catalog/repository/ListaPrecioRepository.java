package com.contaria.catalog.repository;

import com.contaria.catalog.entity.ListaPrecio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ListaPrecioRepository extends JpaRepository<ListaPrecio, Long> {
    List<ListaPrecio> findByActivoTrueOrderByIdAsc();
    Optional<ListaPrecio> findFirstByEsDefaultTrueAndActivoTrue();
}
