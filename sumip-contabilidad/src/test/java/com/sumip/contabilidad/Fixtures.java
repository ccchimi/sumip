package com.sumip.contabilidad;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;
import com.sumip.common.domain.TipoComprobante;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.contabilidad.domain.Cae;
import com.sumip.contabilidad.domain.ClienteFactura;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.LineaFactura;
import com.sumip.contabilidad.domain.SubtotalIvaFactura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Datos de prueba compartidos por los tests del módulo. */
public final class Fixtures {
    public static final LocalDate FECHA = LocalDate.of(2026, 10, 1);

    private Fixtures() {
    }

    public static VentaRegistradaEvent venta(String pedidoId, CondicionIva condicionCliente) {
        return venta(pedidoId, 1, condicionCliente);
    }

    public static VentaRegistradaEvent venta(String pedidoId, int puntoDeVenta, CondicionIva condicionCliente) {
        return new VentaRegistradaEvent(
                pedidoId,
                FECHA,
                puntoDeVenta,
                new VentaRegistradaEvent.Cliente("Cliente de Prueba S.R.L.", "30712345678", condicionCliente,
                        "Calle Falsa 123"),
                List.of(
                        new VentaRegistradaEvent.Item("Notebook", new BigDecimal("1"), new BigDecimal("1000.00"),
                                AlicuotaIva.IVA_21),
                        new VentaRegistradaEvent.Item("Libro", new BigDecimal("2"), new BigDecimal("50.00"),
                                AlicuotaIva.IVA_0)),
                null);
    }

    /** Factura A de 1100 neto: 1000 al 21 % y 100 exentos de IVA. */
    public static Factura facturaA() {
        return factura(TipoComprobante.FACTURA_A, "1100.00", "210.00", "1310.00");
    }

    public static Factura factura(TipoComprobante tipo, String neto, String iva, String total) {
        List<LineaFactura> lineas = List.of(
                new LineaFactura("Notebook", new BigDecimal("1"), new BigDecimal("1000.00"), AlicuotaIva.IVA_21,
                        new BigDecimal("1000.00"), new BigDecimal("210.00"), new BigDecimal("1210.00")),
                new LineaFactura("Libro & <Revista>", new BigDecimal("2"), new BigDecimal("50.00"), AlicuotaIva.IVA_0,
                        new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00")));
        List<SubtotalIvaFactura> subtotales = List.of(
                new SubtotalIvaFactura(AlicuotaIva.IVA_21, new BigDecimal("1000.00"), new BigDecimal("210.00")),
                new SubtotalIvaFactura(AlicuotaIva.IVA_0, new BigDecimal("100.00"), new BigDecimal("0.00")));
        Factura factura = new Factura("pedido-1", tipo, 3, 42, FECHA,
                new ClienteFactura("Cliente de Prueba S.R.L.", "30712345678", CondicionIva.RESPONSABLE_INSCRIPTO,
                        "Calle Falsa 123"),
                lineas, subtotales, new BigDecimal(neto), new BigDecimal(iva), new BigDecimal(total));
        factura.registrarCae(new Cae("12345678000042", FECHA.plusDays(10)));
        return factura;
    }
}
