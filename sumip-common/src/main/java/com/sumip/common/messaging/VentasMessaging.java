package com.sumip.common.messaging;

public final class VentasMessaging {
    private VentasMessaging() {
    }

    public static final String EXCHANGE = "sumip.ventas.exchange";
    public static final String ROUTING_KEY_VENTA_REGISTRADA = "venta.registrada";
    public static final String QUEUE_FACTURACION = "sumip.facturacion.queue";
}
