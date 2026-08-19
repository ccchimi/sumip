package com.sumip.contabilidad.service;

import com.sumip.contabilidad.afip.FacturaPdfGenerator;
import com.sumip.contabilidad.afip.FacturaXmlGenerator;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.repository.FacturaRepository;
import com.sumip.contabilidad.web.dto.FacturaResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ConsultaFacturaService {
    private final FacturaRepository repository;
    private final FacturaXmlGenerator xmlGenerator;
    private final FacturaPdfGenerator pdfGenerator;

    public ConsultaFacturaService(FacturaRepository repository,
                                  FacturaXmlGenerator xmlGenerator,
                                  FacturaPdfGenerator pdfGenerator) {
        this.repository = repository;
        this.xmlGenerator = xmlGenerator;
        this.pdfGenerator = pdfGenerator;
    }

    public List<FacturaResponse> listar() {
        return repository.findAllByOrderByIdDesc().stream()
                .map(FacturaResponse::desde)
                .toList();
    }

    public FacturaResponse obtener(Long id) {
        return FacturaResponse.desde(buscar(id));
    }

    public String xml(Long id) {
        return xmlGenerator.generar(buscar(id));
    }

    public byte[] pdf(Long id) {
        return pdfGenerator.generar(buscar(id));
    }

    public String numeroFormateado(Long id) {
        return buscar(id).numeroFormateado();
    }

    private Factura buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Factura no encontrada: " + id));
    }
}
