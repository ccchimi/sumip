package com.sumip.pedidos.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @Column(nullable = false)
    private int puntoDeVenta;

    @Embedded
    private DatosCliente cliente;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "pedido_id", nullable = false)
    private List<PedidoItem> items = new ArrayList<>();

    private String observaciones;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPedido estado = EstadoPedido.CONFIRMADO;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected Pedido() {
    }

    public Pedido(LocalDate fechaEmision, int puntoDeVenta, DatosCliente cliente,
                  List<PedidoItem> items, String observaciones) {
        this.fechaEmision = fechaEmision;
        this.puntoDeVenta = puntoDeVenta;
        this.cliente = cliente;
        this.items = items;
        this.observaciones = observaciones;
    }

    public BigDecimal totalNeto() {
        return items.stream()
                .map(i -> i.getPrecioUnitarioNeto().multiply(i.getCantidad()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public int getPuntoDeVenta() {
        return puntoDeVenta;
    }

    public DatosCliente getCliente() {
        return cliente;
    }

    public List<PedidoItem> getItems() {
        return items;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
