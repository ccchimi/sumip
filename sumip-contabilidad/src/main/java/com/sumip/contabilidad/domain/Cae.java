package com.sumip.contabilidad.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;

@Embeddable
public class Cae {
    @Column(length = 14)
    private String codigo;

    private LocalDate vencimiento;

    protected Cae() {
    }

    public Cae(String codigo, LocalDate vencimiento) {
        this.codigo = codigo;
        this.vencimiento = vencimiento;
    }

    public String getCodigo() {
        return codigo;
    }

    public LocalDate getVencimiento() {
        return vencimiento;
    }
}
