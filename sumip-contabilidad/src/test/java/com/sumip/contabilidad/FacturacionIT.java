package com.sumip.contabilidad;

import com.sumip.common.domain.CondicionIva;
import com.sumip.common.domain.TipoComprobante;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.common.messaging.VentasMessaging;
import com.sumip.contabilidad.domain.Asiento;
import com.sumip.contabilidad.domain.EstadoFactura;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.messaging.RabbitConsumerConfig;
import com.sumip.contabilidad.repository.AsientoRepository;
import com.sumip.contabilidad.repository.ContadorComprobanteRepository;
import com.sumip.contabilidad.repository.FacturaRepository;
import com.sumip.contabilidad.service.FacturacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class FacturacionIT extends ContenedoresIT {

    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private FacturacionService facturacionService;
    @Autowired
    private FacturaRepository facturaRepository;
    @Autowired
    private AsientoRepository asientoRepository;
    @Autowired
    private ContadorComprobanteRepository contadorRepository;
    @Autowired
    private TransactionTemplate tx;

    @BeforeEach
    void limpiar() {
        asientoRepository.deleteAll();
        facturaRepository.deleteAll();
        contadorRepository.deleteAll();
        rabbitTemplate.execute(canal -> canal.queuePurge(RabbitConsumerConfig.DLQ));
    }

    @Test
    @DisplayName("una venta publicada en RabbitMQ termina en factura autorizada con su asiento balanceado")
    void circuitoCompletoPorMensajeria() {
        String pedidoId = nuevoPedido();
        publicar(Fixtures.venta(pedidoId, CondicionIva.RESPONSABLE_INSCRIPTO));

        Factura factura = await().atMost(Duration.ofSeconds(15))
                .until(() -> facturaRepository.findByPedidoId(pedidoId), java.util.Optional::isPresent)
                .orElseThrow();

        assertThat(factura.getTipoComprobante()).isEqualTo(TipoComprobante.FACTURA_A);
        assertThat(factura.getEstado()).isEqualTo(EstadoFactura.AUTORIZADA);
        assertThat(factura.numeroFormateado()).isEqualTo("0001-00000001");
        assertThat(factura.getImporteTotal()).isEqualByComparingTo("1310.00");

        tx.executeWithoutResult(estado -> {
            Asiento asiento = asientoRepository.findByFacturaId(factura.getId()).orElseThrow();
            assertThat(asiento.estaBalanceado()).isTrue();
            assertThat(asiento.totalDebe()).isEqualByComparingTo("1310.00");
        });
    }

    @Test
    @DisplayName("un mensaje entregado dos veces produce una sola factura y un solo asiento")
    void mensajeDuplicadoNoDuplicaFactura() {
        String pedidoId = nuevoPedido();
        VentaRegistradaEvent venta = Fixtures.venta(pedidoId, CondicionIva.CONSUMIDOR_FINAL);
        publicar(venta);
        publicar(venta);
        publicar(Fixtures.venta(nuevoPedido(), CondicionIva.CONSUMIDOR_FINAL));

        // El tercer mensaje viaja detrás de los dos duplicados: cuando aparece su factura,
        // los duplicados ya fueron procesados.
        await().atMost(Duration.ofSeconds(15)).until(() -> facturaRepository.count() == 2);

        assertThat(facturaRepository.findAll())
                .filteredOn(f -> f.getPedidoId().equals(pedidoId))
                .hasSize(1);
        assertThat(asientoRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("un mensaje que no se puede procesar va a la dead-letter queue en lugar de reintentarse sin fin")
    void mensajeVenenosoVaALaDlq() {
        Message basura = new Message("{esto no es json".getBytes(StandardCharsets.UTF_8),
                contentTypeJson());
        rabbitTemplate.send(VentasMessaging.EXCHANGE, VentasMessaging.ROUTING_KEY_VENTA_REGISTRADA, basura);

        Message enDlq = await().atMost(Duration.ofSeconds(15))
                .until(() -> rabbitTemplate.receive(RabbitConsumerConfig.DLQ), m -> m != null);

        assertThat(new String(enDlq.getBody(), StandardCharsets.UTF_8)).isEqualTo("{esto no es json");
        assertThat(facturaRepository.count()).isZero();
    }

    @Test
    @DisplayName("ventas simultáneas reciben números correlativos, sin huecos ni repetidos")
    void numeracionConcurrente() throws Exception {
        int ventas = 25;
        List<Callable<Long>> tareas = new ArrayList<>();
        CountDownLatch largada = new CountDownLatch(1);
        for (int i = 0; i < ventas; i++) {
            VentaRegistradaEvent venta = Fixtures.venta(nuevoPedido(), CondicionIva.RESPONSABLE_INSCRIPTO);
            tareas.add(() -> {
                largada.await();
                return facturacionService.facturar(venta).getNumero();
            });
        }

        List<Long> numeros = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Future<Long>> futuros = tareas.stream().map(pool::submit).toList();
            largada.countDown();
            for (Future<Long> f : futuros) {
                numeros.add(f.get());
            }
        }

        assertThat(numeros).containsExactlyInAnyOrderElementsOf(
                LongStream.rangeClosed(1, ventas).boxed().toList());
    }

    @Test
    @DisplayName("si dos réplicas facturan el mismo pedido a la vez, la base deja pasar una sola factura")
    void mismoPedidoEnParaleloSeFacturaUnaVez() throws Exception {
        VentaRegistradaEvent venta = Fixtures.venta(nuevoPedido(), CondicionIva.RESPONSABLE_INSCRIPTO);
        CountDownLatch largada = new CountDownLatch(1);
        Callable<Long> facturar = () -> {
            largada.await();
            return facturacionService.facturar(venta).getNumero();
        };

        int exitos = 0;
        int rechazadas = 0;
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Future<Long>> futuros = List.of(
                    pool.submit(facturar), pool.submit(facturar), pool.submit(facturar), pool.submit(facturar));
            largada.countDown();
            for (Future<Long> f : futuros) {
                try {
                    f.get();
                    exitos++;
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(DataIntegrityViolationException.class);
                    rechazadas++;
                }
            }
        }

        assertThat(exitos + rechazadas).isEqualTo(4);
        assertThat(facturaRepository.findByPedidoId(venta.pedidoId())).isPresent();
        assertThat(facturaRepository.count()).isEqualTo(1);
        assertThat(asientoRepository.count()).isEqualTo(1);
        // Las transacciones rechazadas devuelven su número: la próxima venta sigue sin huecos.
        assertThat(facturar(1, CondicionIva.RESPONSABLE_INSCRIPTO)).isEqualTo(2L);
    }

    @Test
    @DisplayName("cada combinación de punto de venta y tipo de comprobante tiene su propia numeración")
    void numeracionIndependientePorPuntoDeVentaYTipo() {
        long a1 = facturar(1, CondicionIva.RESPONSABLE_INSCRIPTO);
        long a2 = facturar(1, CondicionIva.RESPONSABLE_INSCRIPTO);
        long b1 = facturar(1, CondicionIva.CONSUMIDOR_FINAL);
        long otroPv = facturar(2, CondicionIva.RESPONSABLE_INSCRIPTO);

        assertThat(List.of(a1, a2, b1, otroPv)).containsExactly(1L, 2L, 1L, 1L);
    }

    private long facturar(int puntoDeVenta, CondicionIva condicion) {
        return facturacionService.facturar(Fixtures.venta(nuevoPedido(), puntoDeVenta, condicion)).getNumero();
    }

    private void publicar(VentaRegistradaEvent venta) {
        rabbitTemplate.convertAndSend(VentasMessaging.EXCHANGE, VentasMessaging.ROUTING_KEY_VENTA_REGISTRADA, venta);
    }

    private static String nuevoPedido() {
        return UUID.randomUUID().toString();
    }

    private static MessageProperties contentTypeJson() {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return props;
    }
}
