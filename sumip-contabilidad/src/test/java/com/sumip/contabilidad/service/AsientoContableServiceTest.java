package com.sumip.contabilidad.service;

import com.sumip.common.domain.TipoComprobante;
import com.sumip.contabilidad.Fixtures;
import com.sumip.contabilidad.domain.Asiento;
import com.sumip.contabilidad.domain.CuentaContable;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.RenglonAsiento;
import com.sumip.contabilidad.repository.AsientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsientoContableServiceTest {

    @Mock
    private AsientoRepository repository;

    private AsientoContableService service;

    @BeforeEach
    void setUp() {
        service = new AsientoContableService(repository);
    }

    @Test
    @DisplayName("una venta con IVA debita deudores y acredita ventas e IVA débito fiscal")
    void ventaConIva() {
        when(repository.save(any(Asiento.class))).thenAnswer(inv -> inv.getArgument(0));

        Asiento asiento = service.generarParaVenta(Fixtures.facturaA());

        assertThat(asiento.getRenglones())
                .extracting(RenglonAsiento::getCuenta, r -> r.getDebe().toPlainString(), r -> r.getHaber().toPlainString())
                .containsExactly(
                        tuple(CuentaContable.DEUDORES_POR_VENTAS, "1310.00", "0.00"),
                        tuple(CuentaContable.VENTAS, "0.00", "1100.00"),
                        tuple(CuentaContable.IVA_DEBITO_FISCAL, "0.00", "210.00"));
        assertThat(asiento.estaBalanceado()).isTrue();
        assertThat(asiento.getDescripcion()).isEqualTo("Venta segun FACTURA A 0003-00000042");
    }

    @Test
    @DisplayName("una factura C sin IVA discriminado no genera renglón de IVA débito fiscal")
    void ventaSinIva() {
        when(repository.save(any(Asiento.class))).thenAnswer(inv -> inv.getArgument(0));
        Factura facturaC = Fixtures.factura(TipoComprobante.FACTURA_C, "1100.00", "0.00", "1100.00");

        Asiento asiento = service.generarParaVenta(facturaC);

        assertThat(asiento.getRenglones())
                .extracting(RenglonAsiento::getCuenta)
                .containsExactly(CuentaContable.DEUDORES_POR_VENTAS, CuentaContable.VENTAS);
        assertThat(asiento.estaBalanceado()).isTrue();
    }

    @Test
    @DisplayName("rechaza y no persiste un asiento que no cumple la partida doble")
    void rechazaAsientoDesbalanceado() {
        // Total que no es neto + IVA: el asiento no puede cuadrar.
        Factura inconsistente = Fixtures.factura(TipoComprobante.FACTURA_A, "1100.00", "210.00", "1300.00");

        assertThatThrownBy(() -> service.generarParaVenta(inconsistente))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("desbalanceado")
                .hasMessageContaining("debe=1300.00")
                .hasMessageContaining("haber=1310.00");
        verify(repository, never()).save(any());
    }
}
