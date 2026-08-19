package com.sumip.pedidos.web.dto;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;
import com.sumip.pedidos.domain.Pedido;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PedidoResponse(
        Long id,
        LocalDate fechaEmision,
        int puntoDeVenta,
        Cliente cliente,
        List<Item> items,
        String observaciones,
        String estado,
        BigDecimal totalNeto,
        Instant creadoEn
) {
    public record Cliente(String razonSocial, String cuit, CondicionIva condicionIva, String domicilio) {
    }

    public record Item(String descripcion, BigDecimal cantidad, BigDecimal precioUnitarioNeto, AlicuotaIva alicuotaIva) {
    }

    public static PedidoResponse desde(Pedido p) {
        List<Item> items = p.getItems().stream()
                .map(i -> new Item(i.getDescripcion(), i.getCantidad(), i.getPrecioUnitarioNeto(), i.getAlicuotaIva()))
                .toList();
        Cliente cliente = new Cliente(
                p.getCliente().getRazonSocial(),
                p.getCliente().getCuit(),
                p.getCliente().getCondicionIva(),
                p.getCliente().getDomicilio());
        return new PedidoResponse(
                p.getId(), p.getFechaEmision(), p.getPuntoDeVenta(), cliente, items,
                p.getObservaciones(), p.getEstado().name(), p.totalNeto(), p.getCreadoEn());
    }
}
