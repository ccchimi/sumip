package com.sumip.common.domain;

public enum TipoComprobante {
    FACTURA_A("001", 'A'),
    FACTURA_B("006", 'B'),
    FACTURA_C("011", 'C'),
    NOTA_CREDITO_A("003", 'A'),
    NOTA_CREDITO_B("008", 'B'),
    NOTA_CREDITO_C("013", 'C');

    private final String codigoAfip;
    private final char letra;

    TipoComprobante(String codigoAfip, char letra) {
        this.codigoAfip = codigoAfip;
        this.letra = letra;
    }

    public String getCodigoAfip() {
        return codigoAfip;
    }

    public char getLetra() {
        return letra;
    }

    public boolean discriminaIva() {
        return letra == 'A';
    }
}
