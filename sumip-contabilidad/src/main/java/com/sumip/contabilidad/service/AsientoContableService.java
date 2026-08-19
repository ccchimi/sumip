package com.sumip.contabilidad.service;

import com.sumip.contabilidad.domain.Asiento;
import com.sumip.contabilidad.domain.CuentaContable;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.RenglonAsiento;
import com.sumip.contabilidad.repository.AsientoRepository;
import com.sumip.contabilidad.web.dto.AsientoResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class AsientoContableService {
    private final AsientoRepository repository;

    public AsientoContableService(AsientoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Asiento generarParaVenta(Factura factura) {
        List<RenglonAsiento> renglones = new ArrayList<>();
        renglones.add(RenglonAsiento.debe(CuentaContable.DEUDORES_POR_VENTAS, factura.getImporteTotal()));
        renglones.add(RenglonAsiento.haber(CuentaContable.VENTAS, factura.getImporteNeto()));

        if (factura.getImporteIva().compareTo(BigDecimal.ZERO) > 0) {
            renglones.add(RenglonAsiento.haber(CuentaContable.IVA_DEBITO_FISCAL, factura.getImporteIva()));
        }

        String glosa = "Venta segun " + factura.getTipoComprobante().name().replace('_', ' ')
                + " " + factura.numeroFormateado();

        Asiento asiento = new Asiento(factura.getId(), factura.getFechaEmision(), glosa, renglones);

        if (!asiento.estaBalanceado()) {
            throw new IllegalStateException("Asiento desbalanceado para factura " + factura.getId()
                    + ": debe=" + asiento.totalDebe() + " haber=" + asiento.totalHaber());
        }
        return repository.save(asiento);
    }

    @Transactional(readOnly = true)
    public List<AsientoResponse> listar() {
        return repository.findAllByOrderByIdDesc().stream()
                .map(AsientoResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public AsientoResponse obtener(Long id) {
        return repository.findById(id)
                .map(AsientoResponse::desde)
                .orElseThrow(() -> new EntityNotFoundException("Asiento no encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public AsientoResponse porFactura(Long facturaId) {
        return repository.findByFacturaId(facturaId)
                .map(AsientoResponse::desde)
                .orElseThrow(() -> new EntityNotFoundException("No hay asiento para la factura: " + facturaId));
    }
}
