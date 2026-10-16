package com.sumip.contabilidad.calculo;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.event.VentaRegistradaEvent.Item;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculadoraImpuestosTest {

    private final CalculadoraImpuestos calculadora = new CalculadoraImpuestos();

    @ParameterizedTest(name = "{0} sobre neto {1} -> IVA {2}")
    @CsvSource({
            "IVA_21,  1000.00, 210.00",
            "IVA_105, 1000.00, 105.00",
            "IVA_27,  1000.00, 270.00",
            "IVA_0,   1000.00,   0.00"
    })
    @DisplayName("aplica la alícuota correcta a cada renglón")
    void aplicaAlicuota(AlicuotaIva alicuota, String neto, String ivaEsperado) {
        ResultadoCalculo r = calculadora.calcular(List.of(item("Producto", "1", neto, alicuota)));

        assertThat(r.importeNeto()).isEqualByComparingTo(neto);
        assertThat(r.importeIva()).isEqualByComparingTo(ivaEsperado);
        assertThat(r.importeTotal()).isEqualByComparingTo(new BigDecimal(neto).add(new BigDecimal(ivaEsperado)));
    }

    @Test
    @DisplayName("el neto del renglón es cantidad por precio, redondeado a centavos")
    void netoEsCantidadPorPrecio() {
        ResultadoCalculo r = calculadora.calcular(List.of(item("Cable", "2", "333.333", AlicuotaIva.IVA_105)));

        ResultadoCalculo.Renglon renglon = r.renglones().getFirst();
        assertThat(renglon.importeNeto()).isEqualByComparingTo("666.67");
        assertThat(renglon.importeIva()).isEqualByComparingTo("70.00");
        assertThat(renglon.importeTotal()).isEqualByComparingTo("736.67");
    }

    @Test
    @DisplayName("redondea el IVA por renglón, no sobre el total")
    void redondeaPorRenglon() {
        // 0,07 x 21 % = 0,0147 -> 0,01 por renglón. Sobre el total serían 0,21 x 21 % = 0,0441 -> 0,04.
        // Redondear por renglón garantiza que la suma de los renglones coincida con el total del comprobante.
        List<Item> items = List.of(
                item("A", "1", "0.07", AlicuotaIva.IVA_21),
                item("B", "1", "0.07", AlicuotaIva.IVA_21),
                item("C", "1", "0.07", AlicuotaIva.IVA_21));

        ResultadoCalculo r = calculadora.calcular(items);

        assertThat(r.importeIva()).isEqualByComparingTo("0.03");
        BigDecimal sumaRenglones = r.renglones().stream()
                .map(ResultadoCalculo.Renglon::importeIva)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sumaRenglones).isEqualByComparingTo(r.importeIva());
    }

    @Test
    @DisplayName("agrupa subtotales por alícuota respetando el orden de aparición")
    void agrupaSubtotalesPorAlicuota() {
        List<Item> items = List.of(
                item("Notebook", "1", "1000.00", AlicuotaIva.IVA_21),
                item("Libro", "2", "100.00", AlicuotaIva.IVA_0),
                item("Mouse", "3", "50.00", AlicuotaIva.IVA_21),
                item("Alimento", "1", "200.00", AlicuotaIva.IVA_105));

        ResultadoCalculo r = calculadora.calcular(items);

        assertThat(r.subtotalesIva())
                .extracting(ResultadoCalculo.SubtotalIva::alicuotaIva)
                .containsExactly(AlicuotaIva.IVA_21, AlicuotaIva.IVA_0, AlicuotaIva.IVA_105);

        ResultadoCalculo.SubtotalIva iva21 = r.subtotalesIva().getFirst();
        assertThat(iva21.baseImponible()).isEqualByComparingTo("1150.00");
        assertThat(iva21.importeIva()).isEqualByComparingTo("241.50");

        assertThat(r.importeNeto()).isEqualByComparingTo("1550.00");
        assertThat(r.importeIva()).isEqualByComparingTo("262.50");
        assertThat(r.importeTotal()).isEqualByComparingTo("1812.50");
    }

    @Test
    @DisplayName("los subtotales por alícuota suman exactamente el neto y el IVA del comprobante")
    void subtotalesCuadranConTotales() {
        List<Item> items = List.of(
                item("A", "3", "19.99", AlicuotaIva.IVA_21),
                item("B", "7", "3.33", AlicuotaIva.IVA_105),
                item("C", "1", "0.01", AlicuotaIva.IVA_27),
                item("D", "4", "12.345", AlicuotaIva.IVA_21));

        ResultadoCalculo r = calculadora.calcular(items);

        BigDecimal base = r.subtotalesIva().stream()
                .map(ResultadoCalculo.SubtotalIva::baseImponible).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal iva = r.subtotalesIva().stream()
                .map(ResultadoCalculo.SubtotalIva::importeIva).reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(base).isEqualByComparingTo(r.importeNeto());
        assertThat(iva).isEqualByComparingTo(r.importeIva());
        assertThat(r.importeNeto().add(r.importeIva())).isEqualByComparingTo(r.importeTotal());
    }

    @Test
    @DisplayName("todos los importes salen con escala 2")
    void escalaMoneda() {
        ResultadoCalculo r = calculadora.calcular(List.of(item("X", "1.5", "10", AlicuotaIva.IVA_21)));

        assertThat(r.importeNeto().scale()).isEqualTo(2);
        assertThat(r.importeIva().scale()).isEqualTo(2);
        assertThat(r.importeTotal().scale()).isEqualTo(2);
    }

    private static Item item(String descripcion, String cantidad, String precio, AlicuotaIva alicuota) {
        return new Item(descripcion, new BigDecimal(cantidad), new BigDecimal(precio), alicuota);
    }
}
