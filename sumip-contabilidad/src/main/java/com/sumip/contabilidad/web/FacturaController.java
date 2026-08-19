package com.sumip.contabilidad.web;

import com.sumip.common.event.VentaRegistradaEvent;
import com.sumip.contabilidad.service.ConsultaFacturaService;
import com.sumip.contabilidad.service.FacturacionService;
import com.sumip.contabilidad.web.dto.FacturaResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/facturas")
public class FacturaController {
    private final FacturacionService facturacionService;
    private final ConsultaFacturaService consultaService;

    public FacturaController(FacturacionService facturacionService,
                            ConsultaFacturaService consultaService) {
        this.facturacionService = facturacionService;
        this.consultaService = consultaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacturaResponse facturar(@RequestBody VentaRegistradaEvent venta) {
        return FacturaResponse.desde(facturacionService.facturar(venta));
    }

    @GetMapping
    public List<FacturaResponse> listar() {
        return consultaService.listar();
    }

    @GetMapping("/{id}")
    public FacturaResponse obtener(@PathVariable Long id) {
        return consultaService.obtener(id);
    }

    @GetMapping(value = "/{id}/xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String xml(@PathVariable Long id) {
        return consultaService.xml(id);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        byte[] contenido = consultaService.pdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"factura-" + consultaService.numeroFormateado(id) + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(contenido);
    }
}
