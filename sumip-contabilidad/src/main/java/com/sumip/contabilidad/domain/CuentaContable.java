package com.sumip.contabilidad.domain;

public enum CuentaContable {
    CAJA("1.1.01", "Caja"),
    DEUDORES_POR_VENTAS("1.1.03", "Deudores por ventas"),
    IVA_DEBITO_FISCAL("2.1.05", "IVA Debito Fiscal"),
    VENTAS("4.1.01", "Ventas");

    private final String codigo;
    private final String nombre;

    CuentaContable(String codigo, String nombre) {
        this.codigo = codigo;
        this.nombre = nombre;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }
}
