package com.sumip.contabilidad.afip;

import com.sumip.contabilidad.config.EmisorProperties;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.LineaFactura;
import com.sumip.contabilidad.domain.SubtotalIvaFactura;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

@Component
public class FacturaXmlGenerator {
    private static final DateTimeFormatter FECHA_AFIP = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final EmisorProperties emisor;

    public FacturaXmlGenerator(EmisorProperties emisor) {
        this.emisor = emisor;
    }

    public String generar(Factura f) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<Comprobante letra=\"").append(f.getTipoComprobante().getLetra()).append("\">\n");

        xml.append("  <Emisor>\n");
        xml.append("    <RazonSocial>").append(esc(emisor.getRazonSocial())).append("</RazonSocial>\n");
        xml.append("    <Cuit>").append(esc(emisor.getCuit())).append("</Cuit>\n");
        xml.append("    <IngresosBrutos>").append(esc(emisor.getIngresosBrutos())).append("</IngresosBrutos>\n");
        xml.append("  </Emisor>\n");

        xml.append("  <Receptor>\n");
        xml.append("    <RazonSocial>").append(esc(f.getCliente().getRazonSocial())).append("</RazonSocial>\n");
        xml.append("    <DocTipo>80</DocTipo>\n");
        xml.append("    <DocNro>").append(esc(f.getCliente().getCuit())).append("</DocNro>\n");
        xml.append("    <CondicionIVA>").append(f.getCliente().getCondicionIva()).append("</CondicionIVA>\n");
        xml.append("  </Receptor>\n");

        xml.append("  <CbteTipo Id=\"").append(f.getTipoComprobante().getCodigoAfip()).append("\">")
                .append(f.getTipoComprobante()).append("</CbteTipo>\n");
        xml.append("  <Concepto>1</Concepto>\n");
        xml.append("  <PtoVta>").append(String.format("%04d", f.getPuntoDeVenta())).append("</PtoVta>\n");
        xml.append("  <CbteDesde>").append(f.getNumero()).append("</CbteDesde>\n");
        xml.append("  <CbteHasta>").append(f.getNumero()).append("</CbteHasta>\n");
        xml.append("  <CbteFch>").append(f.getFechaEmision().format(FECHA_AFIP)).append("</CbteFch>\n");
        xml.append("  <MonId>PES</MonId>\n");
        xml.append("  <MonCotiz>1</MonCotiz>\n");

        xml.append("  <ImpNeto>").append(monto(f.getImporteNeto())).append("</ImpNeto>\n");
        xml.append("  <ImpIVA>").append(monto(f.getImporteIva())).append("</ImpIVA>\n");
        xml.append("  <ImpTotal>").append(monto(f.getImporteTotal())).append("</ImpTotal>\n");

        if (f.getTipoComprobante().discriminaIva() && !f.getSubtotalesIva().isEmpty()) {
            xml.append("  <Iva>\n");
            for (SubtotalIvaFactura s : f.getSubtotalesIva()) {
                xml.append("    <AlicIva Id=\"").append(s.getAlicuotaIva().getCodigoAfip()).append("\">\n");
                xml.append("      <BaseImp>").append(monto(s.getBaseImponible())).append("</BaseImp>\n");
                xml.append("      <Importe>").append(monto(s.getImporteIva())).append("</Importe>\n");
                xml.append("    </AlicIva>\n");
            }
            xml.append("  </Iva>\n");
        }

        xml.append("  <Detalle>\n");
        for (LineaFactura l : f.getLineas()) {
            xml.append("    <Item>\n");
            xml.append("      <Descripcion>").append(esc(l.getDescripcion())).append("</Descripcion>\n");
            xml.append("      <Cantidad>").append(l.getCantidad().toPlainString()).append("</Cantidad>\n");
            xml.append("      <PrecioUnitario>").append(monto(l.getPrecioUnitarioNeto())).append("</PrecioUnitario>\n");
            xml.append("      <ImporteNeto>").append(monto(l.getImporteNeto())).append("</ImporteNeto>\n");
            xml.append("    </Item>\n");
        }
        xml.append("  </Detalle>\n");

        xml.append("  <CAE>").append(esc(f.getCae().getCodigo())).append("</CAE>\n");
        xml.append("  <CAEFchVto>").append(f.getCae().getVencimiento().format(FECHA_AFIP)).append("</CAEFchVto>\n");
        xml.append("  <Resultado>A</Resultado>\n");
        xml.append("</Comprobante>\n");
        return xml.toString();
    }

    private static String monto(java.math.BigDecimal v) {
        return v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
