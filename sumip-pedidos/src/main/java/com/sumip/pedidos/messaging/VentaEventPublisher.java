package com.sumip.pedidos.messaging;

import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.common.messaging.VentasMessaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class VentaEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(VentaEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public VentaEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publicar(VentaRegistradaEvent evento) {
        rabbitTemplate.convertAndSend(
                VentasMessaging.EXCHANGE,
                VentasMessaging.ROUTING_KEY_VENTA_REGISTRADA,
                evento);
        log.info("Evento VentaRegistrada publicado para pedido {}", evento.pedidoId());
    }
}