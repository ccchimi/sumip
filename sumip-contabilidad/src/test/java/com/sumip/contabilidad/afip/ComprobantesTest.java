package com.sumip.contabilidad.afip;

import com.sumip.common.domain.TipoComprobante;
import com.sumip.contabilidad.Fixtures;
import com.sumip.contabilidad.config.EmisorProperties;
import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.Factura;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class ComprobantesTest {

    private final EmisorProperties emisor = new EmisorProperties();

    @Nested
    @DisplayName("AutorizadorAfipSimulado")
    class Autorizador {
        @Test
        @DisplayName("otorga un CAE de 14 dígitos que vence a los 10 días de la emisión")
        void otorgaCae() {
            Factura factura = Fixtures.facturaA();

            Cae cae = new AutorizadorAfipSimulado().autorizar(factura);

            assertThat(cae.getCodigo()).matches("\\d{14}").endsWith("000042");
            assertThat(cae.getVencimiento()).isEqualTo(Fixtures.FECHA.plusDays(10));
        }
    }

    @Nested
    @DisplayName("FacturaXmlGenerator")
    class Xml {
        @Test
        @DisplayName("emite los campos que pide el web service de AFIP con su formato")
        void camposAfip() {
            String xml = new FacturaXmlGenerator(emisor).generar(Fixtures.facturaA());

            assertThat(xml)
                    .contains("<Comprobante letra=\"A\">")
                    .contains("<CbteTipo Id=\"001\">FACTURA_A</CbteTipo>")
                    .contains("<PtoVta>0003</PtoVta>")
                    .contains("<CbteDesde>42</CbteDesde>")
                    .contains("<CbteFch>20261001</CbteFch>")
                    .contains("<ImpNeto>1100.00</ImpNeto>")
                    .contains("<ImpIVA>210.00</ImpIVA>")
                    .contains("<ImpTotal>1310.00</ImpTotal>")
                    .contains("<AlicIva Id=\"5\">")
                    .contains("<CAE>12345678000042</CAE>")
                    .contains("<CAEFchVto>20261011</CAEFchVto>");
        }

        @Test
        @DisplayName("escapa los caracteres especiales de los textos libres")
        void escapaTexto() {
            String xml = new FacturaXmlGenerator(emisor).generar(Fixtures.facturaA());

            assertThat(xml)
                    .contains("<Descripcion>Libro &amp; &lt;Revista&gt;</Descripcion>")
                    .doesNotContain("Libro & <Revista>");
        }

        @Test
        @DisplayName("una factura B no discrimina IVA")
        void facturaBNoDiscriminaIva() {
            Factura facturaB = Fixtures.factura(TipoComprobante.FACTURA_B, "1100.00", "210.00", "1310.00");

            String xml = new FacturaXmlGenerator(emisor).generar(facturaB);

            assertThat(xml).contains("<Comprobante letra=\"B\">").doesNotContain("<Iva>");
        }
    }

    @Nested
    @DisplayName("FacturaPdfGenerator")
    class Pdf {
        @Test
        @DisplayName("genera un PDF válido")
        void generaPdf() {
            byte[] pdf = new FacturaPdfGenerator(emisor).generar(Fixtures.facturaA());

            assertThat(pdf).isNotEmpty();
            assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        }
    }
}
