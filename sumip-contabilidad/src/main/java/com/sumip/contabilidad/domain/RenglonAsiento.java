package com.sumip.contabilidad.domain;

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
@Table(name = "asiento_renglon")
public class RenglonAsiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CuentaContable cuenta;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal debe;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal haber;

    protected RenglonAsiento() {
    }

    public RenglonAsiento(CuentaContable cuenta, BigDecimal debe, BigDecimal haber) {
        this.cuenta = cuenta;
        this.debe = debe;
        this.haber = haber;
    }

    public static RenglonAsiento debe(CuentaContable cuenta, BigDecimal importe) {
        return new RenglonAsiento(cuenta, importe, BigDecimal.ZERO.setScale(2));
    }

    public static RenglonAsiento haber(CuentaContable cuenta, BigDecimal importe) {
        return new RenglonAsiento(cuenta, BigDecimal.ZERO.setScale(2), importe);
    }

    public Long getId() {
        return id;
    }

    public CuentaContable getCuenta() {
        return cuenta;
    }

    public BigDecimal getDebe() {
        return debe;
    }

    public BigDecimal getHaber() {
        return haber;
    }
}
