package com.contaria.cash.repository;

import com.contaria.cash.entity.Caja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CajaRepository extends JpaRepository<Caja, Long> {
    List<Caja> findBySucursalIdAndActivoTrueOrderByNombreAsc(Long sucursalId);
    Optional<Caja> findByIdAndActivoTrue(Long id);
}
