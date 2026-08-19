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
@Table(name = "factura_linea")
public class LineaFactura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String descripcion;

    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal cantidad;

    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal precioUnitarioNeto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlicuotaIva alicuotaIva;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeNeto;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeIva;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeTotal;

    protected LineaFactura() {
    }

    public LineaFactura(String descripcion, BigDecimal cantidad, BigDecimal precioUnitarioNeto,
                        AlicuotaIva alicuotaIva, BigDecimal importeNeto, BigDecimal importeIva,
                        BigDecimal importeTotal) {
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitarioNeto = precioUnitarioNeto;
        this.alicuotaIva = alicuotaIva;
        this.importeNeto = importeNeto;
        this.importeIva = importeIva;
        this.importeTotal = importeTotal;
    }

    public Long getId() {
        return id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitarioNeto() {
        return precioUnitarioNeto;
    }

    public AlicuotaIva getAlicuotaIva() {
        return alicuotaIva;
    }

    public BigDecimal getImporteNeto() {
        return importeNeto;
    }

    public BigDecimal getImporteIva() {
        return importeIva;
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }
}
