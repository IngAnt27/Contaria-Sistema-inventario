package com.contaria.catalog.repository;

import com.contaria.catalog.entity.UnidadMedida;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnidadMedidaRepository extends JpaRepository<UnidadMedida, Long> {
    List<UnidadMedida> findByActivoTrueOrderByNombreAsc();
}
