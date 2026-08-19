package com.sumip.contabilidad.calculo;

import com.sumip.common.domain.AlicuotaIva;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoCalculo(
        List<Renglon> renglones,
        List<SubtotalIva> subtotalesIva,
        BigDecimal importeNeto,
        BigDecimal importeIva,
        BigDecimal importeTotal
) {
    public record Renglon(
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitarioNeto,
            AlicuotaIva alicuotaIva,
            BigDecimal importeNeto,
            BigDecimal importeIva,
            BigDecimal importeTotal
    ) {
    }

    public record SubtotalIva(
            AlicuotaIva alicuotaIva,
            BigDecimal baseImponible,
            BigDecimal importeIva
    ) {
    }
}
