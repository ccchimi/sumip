package com.sumip.contabilidad.service;

import com.sumip.common.domain.CondicionIva;
import com.sumip.common.domain.TipoComprobante;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.contabilidad.Fixtures;
import com.sumip.contabilidad.afip.AutorizadorAfip;
import com.sumip.contabilidad.calculo.CalculadoraImpuestos;
import com.sumip.contabilidad.config.EmisorProperties;
import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.EstadoFactura;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.repository.FacturaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturacionServiceTest {

    @Mock
    private NumeradorComprobante numerador;
    @Mock
    private AutorizadorAfip autorizador;
    @Mock
    private AsientoContableService asientoService;
    @Mock
    private FacturaRepository facturaRepository;

    private FacturacionService service;

    @BeforeEach
    void setUp() {
        EmisorProperties emisor = new EmisorProperties();
        emisor.setCondicionIva(CondicionIva.RESPONSABLE_INSCRIPTO);
        service = new FacturacionService(new CalculadoraImpuestos(), new SelectorComprobante(emisor),
                numerador, autorizador, asientoService, facturaRepository);
    }

    @Test
    @DisplayName("factura una venta nueva: numera, autoriza, persiste y genera el asiento, en ese orden")
    void facturaVentaNueva() {
        VentaRegistradaEvent venta = Fixtures.venta("pedido-7", 5, CondicionIva.RESPONSABLE_INSCRIPTO);
        when(facturaRepository.findByPedidoId("pedido-7")).thenReturn(Optional.empty());
        when(numerador.siguiente(5, TipoComprobante.FACTURA_A)).thenReturn(18L);
        when(autorizador.autorizar(any())).thenReturn(new Cae("11112222333344", Fixtures.FECHA.plusDays(10)));
        when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

        Factura factura = service.facturar(venta);

        assertThat(factura.getTipoComprobante()).isEqualTo(TipoComprobante.FACTURA_A);
        assertThat(factura.numeroFormateado()).isEqualTo("0005-00000018");
        assertThat(factura.getEstado()).isEqualTo(EstadoFactura.AUTORIZADA);
        assertThat(factura.getCae().getCodigo()).isEqualTo("11112222333344");
        assertThat(factura.getImporteNeto()).isEqualByComparingTo("1100.00");
        assertThat(factura.getImporteIva()).isEqualByComparingTo("210.00");
        assertThat(factura.getImporteTotal()).isEqualByComparingTo("1310.00");
        assertThat(factura.getLineas()).hasSize(2);
        assertThat(factura.getSubtotalesIva()).hasSize(2);

        InOrder orden = inOrder(numerador, autorizador, facturaRepository, asientoService);
        orden.verify(numerador).siguiente(5, TipoComprobante.FACTURA_A);
        orden.verify(autorizador).autorizar(factura);
        orden.verify(facturaRepository).save(factura);
        orden.verify(asientoService).generarParaVenta(factura);
    }

    @Test
    @DisplayName("un consumidor final recibe factura B")
    void consumidorFinalRecibeB() {
        when(facturaRepository.findByPedidoId(any())).thenReturn(Optional.empty());
        when(numerador.siguiente(anyInt(), any())).thenReturn(1L);
        when(autorizador.autorizar(any())).thenReturn(new Cae("1", Fixtures.FECHA));
        when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

        Factura factura = service.facturar(Fixtures.venta("pedido-8", CondicionIva.CONSUMIDOR_FINAL));

        assertThat(factura.getTipoComprobante()).isEqualTo(TipoComprobante.FACTURA_B);
        verify(numerador).siguiente(1, TipoComprobante.FACTURA_B);
    }

    @Test
    @DisplayName("un evento repetido devuelve la factura existente sin consumir número ni pedir otro CAE")
    void eventoRepetidoEsIdempotente() {
        Factura existente = Fixtures.facturaA();
        when(facturaRepository.findByPedidoId("pedido-1")).thenReturn(Optional.of(existente));

        Factura resultado = service.facturar(Fixtures.venta("pedido-1", CondicionIva.RESPONSABLE_INSCRIPTO));

        assertThat(resultado).isSameAs(existente);
        verifyNoInteractions(numerador, autorizador, asientoService);
        verify(facturaRepository, never()).save(any());
    }

    @Test
    @DisplayName("si AFIP rechaza la autorización no se persiste la factura ni el asiento")
    void falloDeAutorizacionNoPersiste() {
        when(facturaRepository.findByPedidoId(any())).thenReturn(Optional.empty());
        when(numerador.siguiente(anyInt(), any())).thenReturn(1L);
        when(autorizador.autorizar(any())).thenThrow(new IllegalStateException("AFIP no disponible"));

        assertThatThrownBy(() -> service.facturar(Fixtures.venta("pedido-9", CondicionIva.MONOTRIBUTO)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("AFIP no disponible");
        verify(facturaRepository, never()).save(any());
        verifyNoInteractions(asientoService);
    }
}
