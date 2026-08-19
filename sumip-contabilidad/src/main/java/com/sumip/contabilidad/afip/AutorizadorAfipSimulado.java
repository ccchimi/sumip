package com.sumip.contabilidad.afip;

import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.Factura;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class AutorizadorAfipSimulado implements AutorizadorAfip {
    private static final Logger log = LoggerFactory.getLogger(AutorizadorAfipSimulado.class);

    @Override
    public Cae autorizar(Factura factura) {
        long parte = ThreadLocalRandom.current().nextLong(0, 100_000_000L);
        String codigo = String.format("%08d%06d", parte, factura.getNumero() % 1_000_000);
        LocalDate vencimiento = factura.getFechaEmision().plusDays(10);
        log.info("CAE simulado {} otorgado al comprobante {} {}",
                codigo, factura.getTipoComprobante(), factura.numeroFormateado());
        return new Cae(codigo, vencimiento);
    }
}
