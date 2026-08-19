package com.sumip.contabilidad.web.dto;

import com.sumip.contabilidad.domain.Asiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AsientoResponse(
        Long id,
        Long facturaId,
        LocalDate fecha,
        String descripcion,
        List<Renglon> renglones,
        BigDecimal totalDebe,
        BigDecimal totalHaber,
        boolean balanceado
) {
    public record Renglon(String cuentaCodigo, String cuentaNombre, BigDecimal debe, BigDecimal haber) {
    }

    public static AsientoResponse desde(Asiento a) {
        List<Renglon> renglones = a.getRenglones().stream()
                .map(r -> new Renglon(
                        r.getCuenta().getCodigo(), r.getCuenta().getNombre(), r.getDebe(), r.getHaber()))
                .toList();
        return new AsientoResponse(
                a.getId(), a.getFacturaId(), a.getFecha(), a.getDescripcion(),
                renglones, a.totalDebe(), a.totalHaber(), a.estaBalanceado());
    }
}
