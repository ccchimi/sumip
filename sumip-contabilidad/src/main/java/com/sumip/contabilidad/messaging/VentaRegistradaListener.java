package com.sumip.contabilidad.messaging;

import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.common.messaging.VentasMessaging;
import com.sumip.contabilidad.service.FacturacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class VentaRegistradaListener {
    private static final Logger log = LoggerFactory.getLogger(VentaRegistradaListener.class);

    private final FacturacionService facturacionService;

    public VentaRegistradaListener(FacturacionService facturacionService) {
        this.facturacionService = facturacionService;
    }

    @RabbitListener(queues = VentasMessaging.QUEUE_FACTURACION)
    public void onVentaRegistrada(VentaRegistradaEvent evento) {
        log.info("Venta recibida para facturar: pedido {}", evento.pedidoId());
        facturacionService.facturar(evento);
    }
}
