package com.sumip.pedidos.web;

import com.sumip.pedidos.service.PedidoService;
import com.sumip.pedidos.web.dto.PedidoResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PedidoController.class,
        properties = {"spring.cloud.config.enabled=false", "eureka.client.enabled=false"})
class PedidoControllerTest {

    private static final String PEDIDO_VALIDO = """
            {
              "fechaEmision": "2026-10-01",
              "puntoDeVenta": 1,
              "cliente": {"razonSocial": "ACME S.A.", "cuit": "30712345678", "condicionIva": "RESPONSABLE_INSCRIPTO"},
              "items": [{"descripcion": "Notebook", "cantidad": 1, "precioUnitarioNeto": 1000.00, "alicuotaIva": "IVA_21"}]
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PedidoService service;

    @Test
    @DisplayName("POST /pedidos válido responde 201 con el pedido creado")
    void creaPedido() throws Exception {
        when(service.crear(any())).thenReturn(new PedidoResponse(1L, LocalDate.of(2026, 10, 1), 1,
                null, List.of(), null, "CONFIRMADO", new BigDecimal("1000.00"), Instant.now()));

        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"));
    }

    @Test
    @DisplayName("rechaza un pedido sin items")
    void rechazaSinItems() throws Exception {
        String sinItems = PEDIDO_VALIDO.replaceAll("\"items\": \\[.*]", "\"items\": []");

        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(sinItems))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("rechaza cantidades en cero y precios negativos")
    void rechazaImportesInvalidos() throws Exception {
        String cantidadCero = PEDIDO_VALIDO.replace("\"cantidad\": 1", "\"cantidad\": 0");
        String precioNegativo = PEDIDO_VALIDO.replace("1000.00", "-1");

        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(cantidadCero))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(precioNegativo))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("rechaza un punto de venta que no es positivo")
    void rechazaPuntoDeVentaInvalido() throws Exception {
        String pvCero = PEDIDO_VALIDO.replace("\"puntoDeVenta\": 1", "\"puntoDeVenta\": 0");

        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pvCero))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET de un pedido inexistente responde 404 como ProblemDetail")
    void pedidoInexistente() throws Exception {
        when(service.buscar(99L)).thenThrow(new EntityNotFoundException("Pedido no encontrado: 99"));

        mvc.perform(get("/pedidos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Pedido no encontrado: 99"));
    }
}
