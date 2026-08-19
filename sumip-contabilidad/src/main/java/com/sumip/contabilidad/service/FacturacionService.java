package com.sumip.contabilidad.service;

import com.sumip.common.domain.TipoComprobante;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.contabilidad.afip.AutorizadorAfip;
import com.sumip.contabilidad.calculo.CalculadoraImpuestos;
import com.sumip.contabilidad.calculo.ResultadoCalculo;
import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.ClienteFactura;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.LineaFactura;
import com.sumip.contabilidad.domain.SubtotalIvaFactura;
import com.sumip.contabilidad.repository.FacturaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FacturacionService {
    private static final Logger log = LoggerFactory.getLogger(FacturacionService.class);

    private final CalculadoraImpuestos calculadora;
    private final SelectorComprobante selector;
    private final NumeradorComprobante numerador;
    private final AutorizadorAfip autorizador;
    private final AsientoContableService asientoService;
    private final FacturaRepository facturaRepository;

    public FacturacionService(CalculadoraImpuestos calculadora,
                              SelectorComprobante selector,
                              NumeradorComprobante numerador,
                              AutorizadorAfip autorizador,
                              AsientoContableService asientoService,
                              FacturaRepository facturaRepository) {
        this.calculadora = calculadora;
        this.selector = selector;
        this.numerador = numerador;
        this.autorizador = autorizador;
        this.asientoService = asientoService;
        this.facturaRepository = facturaRepository;
    }

    @Transactional
    public Factura facturar(VentaRegistradaEvent venta) {
        var existente = facturaRepository.findByPedidoId(venta.pedidoId());
        if (existente.isPresent()) {
            Factura yaFacturada = existente.get();

            yaFacturada.getLineas().size();
            yaFacturada.getSubtotalesIva().size();
            log.info("El pedido {} ya estaba facturado (comprobante {}); se omite.",
                    venta.pedidoId(), yaFacturada.numeroFormateado());
            return yaFacturada;
        }

        ResultadoCalculo calculo = calculadora.calcular(venta.items());

        TipoComprobante tipo = selector.determinar(venta.cliente().condicionIva());
        long numero = numerador.siguiente(venta.puntoDeVenta(), tipo);

        List<LineaFactura> lineas = calculo.renglones().stream()
                .map(r -> new LineaFactura(
                        r.descripcion(), r.cantidad(), r.precioUnitarioNeto(), r.alicuotaIva(),
                        r.importeNeto(), r.importeIva(), r.importeTotal()))
                .toList();

        List<SubtotalIvaFactura> subtotales = calculo.subtotalesIva().stream()
                .map(s -> new SubtotalIvaFactura(s.alicuotaIva(), s.baseImponible(), s.importeIva()))
                .toList();

        ClienteFactura cliente = new ClienteFactura(
                venta.cliente().razonSocial(),
                venta.cliente().cuit(),
                venta.cliente().condicionIva(),
                venta.cliente().domicilio());

        Factura factura = new Factura(
                venta.pedidoId(), tipo, venta.puntoDeVenta(), numero, venta.fechaEmision(),
                cliente, lineas, subtotales,
                calculo.importeNeto(), calculo.importeIva(), calculo.importeTotal());

        Cae cae = autorizador.autorizar(factura);
        factura.registrarCae(cae);
        Factura guardada = facturaRepository.save(factura);

        asientoService.generarParaVenta(guardada);

        log.info("Facturado pedido {} -> {} {} (CAE {})",
                venta.pedidoId(), tipo, guardada.numeroFormateado(), cae.getCodigo());
        return guardada;
    }
}
