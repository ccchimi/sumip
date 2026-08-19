package com.sumip.common.event;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VentaRegistradaEvent(
        String pedidoId,
        LocalDate fechaEmision,
        int puntoDeVenta,
        Cliente cliente,
        List<Item> items,
        String observaciones
) {
    public record Cliente(
            String razonSocial,
            String cuit,
            CondicionIva condicionIva,
            String domicilio
    ) {
    }

    public record Item(
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitarioNeto,
            AlicuotaIva alicuotaIva
    ) {
    }
}
