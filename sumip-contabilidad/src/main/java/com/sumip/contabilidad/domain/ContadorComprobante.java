package com.sumip.contabilidad.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "contador_comprobante")
public class ContadorComprobante {
    @Id
    @Column(length = 20)
    private String clave;

    @Column(nullable = false)
    private long ultimoNumero;

    @Version
    private long version;

    protected ContadorComprobante() {
    }

    public ContadorComprobante(String clave, long ultimoNumero) {
        this.clave = clave;
        this.ultimoNumero = ultimoNumero;
    }

    public long siguiente() {
        return ++ultimoNumero;
    }

    public String getClave() {
        return clave;
    }

    public long getUltimoNumero() {
        return ultimoNumero;
    }
}
