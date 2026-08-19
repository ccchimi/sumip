package com.sumip.contabilidad.domain;

import com.sumip.common.domain.AlicuotaIva;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "factura_subtotal_iva")
public class SubtotalIvaFactura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlicuotaIva alicuotaIva;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal baseImponible;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeIva;

    protected SubtotalIvaFactura() {
    }

    public SubtotalIvaFactura(AlicuotaIva alicuotaIva, BigDecimal baseImponible, BigDecimal importeIva) {
        this.alicuotaIva = alicuotaIva;
        this.baseImponible = baseImponible;
        this.importeIva = importeIva;
    }

    public Long getId() {
        return id;
    }

    public AlicuotaIva getAlicuotaIva() {
        return alicuotaIva;
    }

    public BigDecimal getBaseImponible() {
        return baseImponible;
    }

    public BigDecimal getImporteIva() {
        return importeIva;
    }
}
