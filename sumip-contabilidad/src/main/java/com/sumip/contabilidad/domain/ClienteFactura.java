package com.sumip.contabilidad.domain;

import com.sumip.common.domain.CondicionIva;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class ClienteFactura {
    @Column(nullable = false)
    private String razonSocial;

    @Column(nullable = false, length = 13)
    private String cuit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CondicionIva condicionIva;

    private String domicilio;

    protected ClienteFactura() {
    }

    public ClienteFactura(String razonSocial, String cuit, CondicionIva condicionIva, String domicilio) {
        this.razonSocial = razonSocial;
        this.cuit = cuit;
        this.condicionIva = condicionIva;
        this.domicilio = domicilio;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getCuit() {
        return cuit;
    }

    public CondicionIva getCondicionIva() {
        return condicionIva;
    }

    public String getDomicilio() {
        return domicilio;
    }
}
