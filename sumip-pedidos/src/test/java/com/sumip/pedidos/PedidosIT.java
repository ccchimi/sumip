package com.sumip.pedidos;

import com.sumip.common.domain.CondicionIva;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.common.messaging.VentasMessaging;
import com.sumip.pedidos.repository.PedidoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PedidosIT {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    static {
        POSTGRES.start();
        RABBIT.start();
    }

    @Autowired
    private TestRestTemplate http;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private RabbitAdmin rabbitAdmin;
    @Autowired
    private TopicExchange ventasExchange;
    @Autowired
    private PedidoRepository repository;

    @Test
    @DisplayName("crear un pedido lo persiste y publica VentaRegistrada con el contrato que espera Contabilidad")
    void creaPedidoYPublicaEvento() {
        // Cola propia del test, atada al mismo exchange y routing key que usa Contabilidad.
        Queue escucha = new AnonymousQueue();
        rabbitAdmin.declareQueue(escucha);
        rabbitAdmin.declareBinding(BindingBuilder.bind(escucha).to(ventasExchange)
                .with(VentasMessaging.ROUTING_KEY_VENTA_REGISTRADA));

        String body = """
                {
                  "fechaEmision": "2026-10-01",
                  "puntoDeVenta": 4,
                  "cliente": {"razonSocial": "ACME S.A.", "cuit": "30712345678",
                              "condicionIva": "RESPONSABLE_INSCRIPTO", "domicilio": "Av. Corrientes 1234"},
                  "items": [
                    {"descripcion": "Notebook", "cantidad": 1, "precioUnitarioNeto": 1000.00, "alicuotaIva": "IVA_21"},
                    {"descripcion": "Libro", "cantidad": 2, "precioUnitarioNeto": 50.00, "alicuotaIva": "IVA_0"}
                  ]
                }
                """;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Map<String, Object>> respuesta = http.exchange("/pedidos", org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(body, headers), new ParameterizedTypeReference<>() {
                });

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long id = ((Number) respuesta.getBody().get("id")).longValue();
        assertThat(repository.findById(id)).isPresent();

        Object recibido = rabbitTemplate.receiveAndConvert(escucha.getName(), 10_000,
                new ParameterizedTypeReference<VentaRegistradaEvent>() {
                });
        assertThat(recibido).isInstanceOf(VentaRegistradaEvent.class);
        VentaRegistradaEvent evento = (VentaRegistradaEvent) recibido;
        assertThat(evento.pedidoId()).isEqualTo(String.valueOf(id));
        assertThat(evento.puntoDeVenta()).isEqualTo(4);
        assertThat(evento.cliente().condicionIva()).isEqualTo(CondicionIva.RESPONSABLE_INSCRIPTO);
        assertThat(evento.items()).hasSize(2);
    }

    @Test
    @DisplayName("un pedido inválido no se persiste")
    void pedidoInvalidoNoSePersiste() {
        long antes = repository.count();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> respuesta = http.postForEntity("/pedidos",
                new HttpEntity<>("{\"puntoDeVenta\": 1, \"items\": []}", headers), String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(repository.count()).isEqualTo(antes);
    }
}
