package com.sumip.contabilidad.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumip.common.messaging.VentasMessaging;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConsumerConfig {
    public static final String DLQ = VentasMessaging.QUEUE_FACTURACION + ".dlq";

    @Bean
    TopicExchange ventasExchange() {
        return new TopicExchange(VentasMessaging.EXCHANGE, true, false);
    }

    @Bean
    Queue facturacionQueue() {
        return QueueBuilder.durable(VentasMessaging.QUEUE_FACTURACION)
                .deadLetterExchange("")
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Queue facturacionDlq() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding facturacionBinding(Queue facturacionQueue, TopicExchange ventasExchange) {
        return BindingBuilder.bind(facturacionQueue)
                .to(ventasExchange)
                .with(VentasMessaging.ROUTING_KEY_VENTA_REGISTRADA);
    }

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
