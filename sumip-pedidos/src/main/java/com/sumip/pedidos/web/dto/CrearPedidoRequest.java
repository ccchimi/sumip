package com.sumip.pedidos.web.dto;

import com.sumip.common.domain.AlicuotaIva;
import com.sumip.common.domain.CondicionIva;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CrearPedidoRequest(

        @NotNull LocalDate fechaEmision,
        @Positive int puntoDeVenta,
        @NotNull @Valid Cliente cliente,
        @NotEmpty @Valid List<Item> items,
        String observaciones
) {
    public record Cliente(
            @NotBlank String razonSocial,
            @NotBlank String cuit,
            @NotNull CondicionIva condicionIva,
            String domicilio
    ) {
    }

    public record Item(
            @NotBlank String descripcion,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal cantidad,
            @NotNull @DecimalMin(value = "0.00") BigDecimal precioUnitarioNeto,
            @NotNull AlicuotaIva alicuotaIva
    ) {
    }
}
