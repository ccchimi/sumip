package com.sumip.contabilidad.afip;

import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.Factura;

public interface AutorizadorAfip {
    Cae autorizar(Factura factura);
}
