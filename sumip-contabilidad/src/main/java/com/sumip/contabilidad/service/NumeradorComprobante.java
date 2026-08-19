package com.sumip.contabilidad.service;

import com.sumip.common.domain.TipoComprobante;
import com.sumip.contabilidad.domain.ContadorComprobante;
import com.sumip.contabilidad.repository.ContadorComprobanteRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NumeradorComprobante {
    private final ContadorComprobanteRepository repository;

    public NumeradorComprobante(ContadorComprobanteRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long siguiente(int puntoDeVenta, TipoComprobante tipo) {
        String clave = String.format("%04d-%s", puntoDeVenta, tipo.getCodigoAfip());
        ContadorComprobante contador = repository.findByClave(clave)
                .orElseGet(() -> new ContadorComprobante(clave, 0L));
        long numero = contador.siguiente();
        repository.save(contador);
        return numero;
    }
}
