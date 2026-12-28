package com.contaria.catalog.repository;

import com.contaria.catalog.entity.DefinicionAtributo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DefinicionAtributoRepository extends JpaRepository<DefinicionAtributo, Long> {
    List<DefinicionAtributo> findByActivoTrueOrderByEtiquetaAsc();
    List<DefinicionAtributo> findByActivoTrueAndRequeridoTrue();
}
