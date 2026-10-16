package com.sumip.contabilidad.service;

import com.sumip.common.domain.CondicionIva;
import com.sumip.common.domain.TipoComprobante;
import com.sumip.contabilidad.config.EmisorProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class SelectorComprobanteTest {

    @ParameterizedTest(name = "emisor RI, cliente {0} -> {1}")
    @CsvSource({
            "RESPONSABLE_INSCRIPTO, FACTURA_A",
            "MONOTRIBUTO,           FACTURA_B",
            "EXENTO,                FACTURA_B",
            "CONSUMIDOR_FINAL,      FACTURA_B"
    })
    @DisplayName("un emisor Responsable Inscripto emite A solo a otro RI y B al resto")
    void emisorResponsableInscripto(CondicionIva cliente, TipoComprobante esperado) {
        SelectorComprobante selector = new SelectorComprobante(emisor(CondicionIva.RESPONSABLE_INSCRIPTO));

        assertThat(selector.determinar(cliente)).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "emisor {0} -> siempre factura C")
    @EnumSource(value = CondicionIva.class, names = {"MONOTRIBUTO", "EXENTO"})
    @DisplayName("un emisor que no es RI emite factura C sin importar el cliente")
    void emisorNoInscriptoEmiteC(CondicionIva condicionEmisor) {
        SelectorComprobante selector = new SelectorComprobante(emisor(condicionEmisor));

        for (CondicionIva cliente : CondicionIva.values()) {
            assertThat(selector.determinar(cliente)).isEqualTo(TipoComprobante.FACTURA_C);
        }
    }

    private static EmisorProperties emisor(CondicionIva condicion) {
        EmisorProperties props = new EmisorProperties();
        props.setCondicionIva(condicion);
        return props;
    }
}
