package com.sumip.contabilidad.calculo;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.event.VentaRegistradaEvent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CalculadoraImpuestos {
    private static final int ESCALA_MONEDA = 2;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;

    public ResultadoCalculo calcular(List<VentaRegistradaEvent.Item> items) {
        List<ResultadoCalculo.Renglon> renglones = new ArrayList<>();

        Map<AlicuotaIva, BigDecimal> baseporAlicuota = new LinkedHashMap<>();
        Map<AlicuotaIva, BigDecimal> ivaPorAlicuota = new LinkedHashMap<>();

        BigDecimal totalNeto = BigDecimal.ZERO;
        BigDecimal totalIva = BigDecimal.ZERO;

        for (VentaRegistradaEvent.Item item : items) {
            BigDecimal neto = item.precioUnitarioNeto()
                    .multiply(item.cantidad())
                    .setScale(ESCALA_MONEDA, REDONDEO);

            BigDecimal iva = neto.multiply(item.alicuotaIva().getFactor())
                    .setScale(ESCALA_MONEDA, REDONDEO);

            BigDecimal total = neto.add(iva);

            renglones.add(new ResultadoCalculo.Renglon(
                    item.descripcion(),
                    item.cantidad(),
                    item.precioUnitarioNeto(),
                    item.alicuotaIva(),
                    neto, iva, total));

            baseporAlicuota.merge(item.alicuotaIva(), neto, BigDecimal::add);
            ivaPorAlicuota.merge(item.alicuotaIva(), iva, BigDecimal::add);

            totalNeto = totalNeto.add(neto);
            totalIva = totalIva.add(iva);
        }

        List<ResultadoCalculo.SubtotalIva> subtotales = new ArrayList<>();
        for (AlicuotaIva alicuota : baseporAlicuota.keySet()) {
            subtotales.add(new ResultadoCalculo.SubtotalIva(
                    alicuota,
                    baseporAlicuota.get(alicuota),
                    ivaPorAlicuota.get(alicuota)));
        }

        BigDecimal total = totalNeto.add(totalIva);
        return new ResultadoCalculo(
                renglones,
                subtotales,
                totalNeto.setScale(ESCALA_MONEDA, REDONDEO),
                totalIva.setScale(ESCALA_MONEDA, REDONDEO),
                total.setScale(ESCALA_MONEDA, REDONDEO));
    }
}
