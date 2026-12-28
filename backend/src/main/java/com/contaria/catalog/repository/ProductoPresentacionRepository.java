package com.contaria.catalog.repository;

import com.contaria.catalog.entity.ProductoPresentacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductoPresentacionRepository extends JpaRepository<ProductoPresentacion, Long> {
    Optional<ProductoPresentacion> findByCodigoBarrasAndActivoTrue(String codigoBarras);
}
