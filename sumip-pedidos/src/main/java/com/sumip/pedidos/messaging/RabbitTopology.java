package com.sumip.pedidos.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumip.common.messaging.VentasMessaging;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitTopology {
    @Bean
    TopicExchange ventasExchange() {
        return new TopicExchange(VentasMessaging.EXCHANGE, true, false);
    }

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
