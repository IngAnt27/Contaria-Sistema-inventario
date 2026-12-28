package com.contaria.config.repository;

import com.contaria.config.entity.ConfiguracionNegocio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracionNegocioRepository extends JpaRepository<ConfiguracionNegocio, Long> {
    Optional<ConfiguracionNegocio> findFirstByOrderByIdAsc();
}
