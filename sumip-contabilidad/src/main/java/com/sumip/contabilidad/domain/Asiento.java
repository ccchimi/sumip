package com.sumip.contabilidad.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "asiento")
public class Asiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long facturaId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "asiento_id", nullable = false)
    private List<RenglonAsiento> renglones = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected Asiento() {
    }

    public Asiento(Long facturaId, LocalDate fecha, String descripcion, List<RenglonAsiento> renglones) {
        this.facturaId = facturaId;
        this.fecha = fecha;
        this.descripcion = descripcion;
        this.renglones = renglones;
    }

    public BigDecimal totalDebe() {
        return renglones.stream().map(RenglonAsiento::getDebe).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalHaber() {
        return renglones.stream().map(RenglonAsiento::getHaber).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean estaBalanceado() {
        return totalDebe().compareTo(totalHaber()) == 0;
    }

    public Long getId() {
        return id;
    }

    public Long getFacturaId() {
        return facturaId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public List<RenglonAsiento> getRenglones() {
        return renglones;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
