package com.sumip.contabilidad.service;

import com.sumip.common.domain.CondicionIva;
import com.sumip.common.domain.TipoComprobante;
import com.sumip.contabilidad.config.EmisorProperties;
import org.springframework.stereotype.Component;

@Component
public class SelectorComprobante {
    private final EmisorProperties emisor;

    public SelectorComprobante(EmisorProperties emisor) {
        this.emisor = emisor;
    }

    public TipoComprobante determinar(CondicionIva condicionCliente) {
        if (emisor.getCondicionIva() != CondicionIva.RESPONSABLE_INSCRIPTO) {
            return TipoComprobante.FACTURA_C;
        }
        return condicionCliente == CondicionIva.RESPONSABLE_INSCRIPTO
                ? TipoComprobante.FACTURA_A
                : TipoComprobante.FACTURA_B;
    }
}
