package com.sumip.contabilidad.repository;

import com.sumip.contabilidad.domain.Factura;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacturaRepository extends JpaRepository<Factura, Long> {
    Optional<Factura> findByPedidoId(String pedidoId);

    boolean existsByPedidoId(String pedidoId);

    List<Factura> findAllByOrderByIdDesc();
}
