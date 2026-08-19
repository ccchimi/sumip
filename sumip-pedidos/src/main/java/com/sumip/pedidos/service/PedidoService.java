package com.sumip.pedidos.service;

import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.pedidos.domain.DatosCliente;
import com.sumip.pedidos.domain.Pedido;
import com.sumip.pedidos.domain.PedidoItem;
import com.sumip.pedidos.messaging.VentaEventPublisher;
import com.sumip.pedidos.repository.PedidoRepository;
import com.sumip.pedidos.web.dto.CrearPedidoRequest;
import com.sumip.pedidos.web.dto.PedidoResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PedidoService {
    private final PedidoRepository repository;
    private final VentaEventPublisher publisher;

    public PedidoService(PedidoRepository repository, VentaEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Transactional
    public PedidoResponse crear(CrearPedidoRequest req) {
        List<PedidoItem> items = req.items().stream()
                .map(i -> new PedidoItem(
                        i.descripcion(), i.cantidad(), i.precioUnitarioNeto(), i.alicuotaIva()))
                .toList();

        DatosCliente cliente = new DatosCliente(
                req.cliente().razonSocial(),
                req.cliente().cuit(),
                req.cliente().condicionIva(),
                req.cliente().domicilio());

        Pedido pedido = new Pedido(
                req.fechaEmision(), req.puntoDeVenta(), cliente, items, req.observaciones());
        Pedido guardado = repository.save(pedido);

        publisher.publicar(mapearEvento(guardado));
        return PedidoResponse.desde(guardado);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id) {
        Pedido pedido = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + id));
        return PedidoResponse.desde(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar() {
        return repository.findAll().stream().map(PedidoResponse::desde).toList();
    }

    private VentaRegistradaEvent mapearEvento(Pedido p) {
        List<VentaRegistradaEvent.Item> items = p.getItems().stream()
                .map(i -> new VentaRegistradaEvent.Item(
                        i.getDescripcion(), i.getCantidad(), i.getPrecioUnitarioNeto(), i.getAlicuotaIva()))
                .toList();

        VentaRegistradaEvent.Cliente cliente = new VentaRegistradaEvent.Cliente(
                p.getCliente().getRazonSocial(),
                p.getCliente().getCuit(),
                p.getCliente().getCondicionIva(),
                p.getCliente().getDomicilio());

        return new VentaRegistradaEvent(
                String.valueOf(p.getId()),
                p.getFechaEmision(),
                p.getPuntoDeVenta(),
                cliente,
                items,
                p.getObservaciones());
    }
}
