package com.sumip.contabilidad.web;

import com.sumip.contabilidad.service.AsientoContableService;
import com.sumip.contabilidad.web.dto.AsientoResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/asientos")
public class AsientoController {
    private final AsientoContableService service;

    public AsientoController(AsientoContableService service) {
        this.service = service;
    }

    @GetMapping
    public List<AsientoResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public AsientoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/factura/{facturaId}")
    public AsientoResponse porFactura(@PathVariable Long facturaId) {
        return service.porFactura(facturaId);
    }
}
