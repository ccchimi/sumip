package com.sumip.pedidos.domain;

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
@Table(name = "pedido_item")
public class PedidoItem {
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

    protected PedidoItem() {
    }

    public PedidoItem(String descripcion, BigDecimal cantidad, BigDecimal precioUnitarioNeto, AlicuotaIva alicuotaIva) {
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitarioNeto = precioUnitarioNeto;
        this.alicuotaIva = alicuotaIva;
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
}