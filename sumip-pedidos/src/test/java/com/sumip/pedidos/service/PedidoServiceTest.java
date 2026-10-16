package com.sumip.pedidos.service;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;
import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.pedidos.domain.Pedido;
import com.sumip.pedidos.messaging.VentaEventPublisher;
import com.sumip.pedidos.repository.PedidoRepository;
import com.sumip.pedidos.web.dto.CrearPedidoRequest;
import com.sumip.pedidos.web.dto.PedidoResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository repository;
    @Mock
    private VentaEventPublisher publisher;

    private PedidoService service;

    @BeforeEach
    void setUp() {
        service = new PedidoService(repository, publisher);
    }

    @Test
    @DisplayName("crear persiste el pedido y publica la venta con el id asignado por la base")
    void creaYPublica() {
        when(repository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 15L);
            return p;
        });

        PedidoResponse respuesta = service.crear(request());

        ArgumentCaptor<VentaRegistradaEvent> evento = ArgumentCaptor.forClass(VentaRegistradaEvent.class);
        verify(publisher).publicar(evento.capture());
        VentaRegistradaEvent e = evento.getValue();

        assertThat(e.pedidoId()).isEqualTo("15");
        assertThat(e.puntoDeVenta()).isEqualTo(2);
        assertThat(e.fechaEmision()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(e.cliente().cuit()).isEqualTo("20304050607");
        assertThat(e.cliente().condicionIva()).isEqualTo(CondicionIva.CONSUMIDOR_FINAL);
        assertThat(e.items())
                .extracting(VentaRegistradaEvent.Item::descripcion, VentaRegistradaEvent.Item::alicuotaIva)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Teclado", AlicuotaIva.IVA_21),
                        org.assertj.core.groups.Tuple.tuple("Manual", AlicuotaIva.IVA_0));

        assertThat(respuesta.id()).isEqualTo(15L);
        assertThat(respuesta.estado()).isEqualTo("CONFIRMADO");
        assertThat(respuesta.totalNeto()).isEqualByComparingTo("170.00");
    }

    @Test
    @DisplayName("si la persistencia falla no se publica ningún evento")
    void falloAlPersistirNoPublica() {
        when(repository.save(any(Pedido.class))).thenThrow(new IllegalStateException("base caída"));

        assertThatThrownBy(() -> service.crear(request())).hasMessage("base caída");
        verify(publisher, never()).publicar(any());
    }

    @Test
    @DisplayName("buscar un pedido inexistente lanza EntityNotFoundException")
    void buscarInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
    }

    static CrearPedidoRequest request() {
        return new CrearPedidoRequest(
                LocalDate.of(2026, 10, 1),
                2,
                new CrearPedidoRequest.Cliente("Juan Pérez", "20304050607", CondicionIva.CONSUMIDOR_FINAL, null),
                List.of(
                        new CrearPedidoRequest.Item("Teclado", new BigDecimal("2"), new BigDecimal("75.00"),
                                AlicuotaIva.IVA_21),
                        new CrearPedidoRequest.Item("Manual", new BigDecimal("1"), new BigDecimal("20.00"),
                                AlicuotaIva.IVA_0)),
                null);
    }
}
