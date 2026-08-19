package com.sumip.contabilidad.web.dto;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;
import com.sumip.contabilidad.domain.Factura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FacturaResponse(
        Long id,
        String pedidoId,
        String tipoComprobante,
        char letra,
        String codigoAfip,
        int puntoDeVenta,
        long numero,
        String numeroFormateado,
        LocalDate fechaEmision,
        Cliente cliente,
        List<Linea> lineas,
        List<SubtotalIva> subtotalesIva,
        BigDecimal importeNeto,
        BigDecimal importeIva,
        BigDecimal importeTotal,
        String cae,
        LocalDate vencimientoCae,
        String estado
) {
    public record Cliente(String razonSocial, String cuit, CondicionIva condicionIva, String domicilio) {
    }

    public record Linea(String descripcion, BigDecimal cantidad, BigDecimal precioUnitarioNeto,
                        AlicuotaIva alicuotaIva, BigDecimal importeNeto, BigDecimal importeIva,
                        BigDecimal importeTotal) {
    }

    public record SubtotalIva(AlicuotaIva alicuotaIva, BigDecimal baseImponible, BigDecimal importeIva) {
    }

    public static FacturaResponse desde(Factura f) {
        List<Linea> lineas = f.getLineas().stream()
                .map(l -> new Linea(l.getDescripcion(), l.getCantidad(), l.getPrecioUnitarioNeto(),
                        l.getAlicuotaIva(), l.getImporteNeto(), l.getImporteIva(), l.getImporteTotal()))
                .toList();
        List<SubtotalIva> subtotales = f.getSubtotalesIva().stream()
                .map(s -> new SubtotalIva(s.getAlicuotaIva(), s.getBaseImponible(), s.getImporteIva()))
                .toList();
        Cliente cliente = new Cliente(
                f.getCliente().getRazonSocial(), f.getCliente().getCuit(),
                f.getCliente().getCondicionIva(), f.getCliente().getDomicilio());

        return new FacturaResponse(
                f.getId(), f.getPedidoId(), f.getTipoComprobante().name(),
                f.getTipoComprobante().getLetra(), f.getTipoComprobante().getCodigoAfip(),
                f.getPuntoDeVenta(), f.getNumero(), f.numeroFormateado(), f.getFechaEmision(),
                cliente, lineas, subtotales,
                f.getImporteNeto(), f.getImporteIva(), f.getImporteTotal(),
                f.getCae() != null ? f.getCae().getCodigo() : null,
                f.getCae() != null ? f.getCae().getVencimiento() : null,
                f.getEstado() != null ? f.getEstado().name() : null);
    }
}
