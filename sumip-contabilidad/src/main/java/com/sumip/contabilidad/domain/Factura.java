package com.sumip.contabilidad.domain;

import com.sumip.common.domain.TipoComprobante;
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
@Table(name = "factura")
public class Factura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Respaldo en la base de la idempotencia: aunque dos réplicas procesen el mismo
    // evento a la vez, un pedido nunca queda con dos facturas.
    @Column(nullable = false, unique = true)
    private String pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoComprobante tipoComprobante;

    @Column(nullable = false)
    private int puntoDeVenta;

    @Column(nullable = false)
    private long numero;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @Embedded
    private ClienteFactura cliente;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "factura_id", nullable = false)
    private List<LineaFactura> lineas = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "factura_id", nullable = false)
    private List<SubtotalIvaFactura> subtotalesIva = new ArrayList<>();

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeNeto;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeIva;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal importeTotal;

    @Embedded
    private Cae cae;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoFactura estado;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected Factura() {
    }

    public Factura(String pedidoId, TipoComprobante tipoComprobante, int puntoDeVenta, long numero,
                   LocalDate fechaEmision, ClienteFactura cliente, List<LineaFactura> lineas,
                   List<SubtotalIvaFactura> subtotalesIva, BigDecimal importeNeto, BigDecimal importeIva,
                   BigDecimal importeTotal) {
        this.pedidoId = pedidoId;
        this.tipoComprobante = tipoComprobante;
        this.puntoDeVenta = puntoDeVenta;
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.cliente = cliente;
        this.lineas = lineas;
        this.subtotalesIva = subtotalesIva;
        this.importeNeto = importeNeto;
        this.importeIva = importeIva;
        this.importeTotal = importeTotal;
    }

    public void registrarCae(Cae cae) {
        this.cae = cae;
        this.estado = EstadoFactura.AUTORIZADA;
    }

    public String numeroFormateado() {
        return String.format("%04d-%08d", puntoDeVenta, numero);
    }

    public Long getId() {
        return id;
    }

    public String getPedidoId() {
        return pedidoId;
    }

    public TipoComprobante getTipoComprobante() {
        return tipoComprobante;
    }

    public int getPuntoDeVenta() {
        return puntoDeVenta;
    }

    public long getNumero() {
        return numero;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public ClienteFactura getCliente() {
        return cliente;
    }

    public List<LineaFactura> getLineas() {
        return lineas;
    }

    public List<SubtotalIvaFactura> getSubtotalesIva() {
        return subtotalesIva;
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

    public Cae getCae() {
        return cae;
    }

    public EstadoFactura getEstado() {
        return estado;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
