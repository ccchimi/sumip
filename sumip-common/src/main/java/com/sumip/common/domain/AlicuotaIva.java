package com.sumip.common.domain;

import java.math.BigDecimal;

public enum AlicuotaIva {
    IVA_0("3", new BigDecimal("0.00")),
    IVA_105("4", new BigDecimal("10.50")),
    IVA_21("5", new BigDecimal("21.00")),
    IVA_27("6", new BigDecimal("27.00"));

    private final String codigoAfip;
    private final BigDecimal porcentaje;

    AlicuotaIva(String codigoAfip, BigDecimal porcentaje) {
        this.codigoAfip = codigoAfip;
        this.porcentaje = porcentaje;
    }

    public String getCodigoAfip() {
        return codigoAfip;
    }

    public BigDecimal getPorcentaje() {
        return porcentaje;
    }

    public BigDecimal getFactor() {
        return porcentaje.movePointLeft(2);
    }
}
