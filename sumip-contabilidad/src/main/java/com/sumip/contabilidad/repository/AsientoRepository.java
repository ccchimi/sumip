package com.sumip.contabilidad.repository;

import com.sumip.contabilidad.domain.Asiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsientoRepository extends JpaRepository<Asiento, Long> {
    Optional<Asiento> findByFacturaId(Long facturaId);

    List<Asiento> findAllByOrderByIdDesc();
}
