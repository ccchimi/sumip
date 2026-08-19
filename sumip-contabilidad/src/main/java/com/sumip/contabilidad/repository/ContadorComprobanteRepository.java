package com.sumip.contabilidad.repository;

import com.sumip.contabilidad.domain.ContadorComprobante;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface ContadorComprobanteRepository extends JpaRepository<ContadorComprobante, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ContadorComprobante> findByClave(String clave);
}
