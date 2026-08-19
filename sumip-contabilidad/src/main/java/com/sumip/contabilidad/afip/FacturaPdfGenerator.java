package com.sumip.contabilidad.afip;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sumip.contabilidad.config.EmisorProperties;
import com.sumip.contabilidad.domain.Factura;
import com.sumip.contabilidad.domain.LineaFactura;
import com.sumip.contabilidad.domain.SubtotalIvaFactura;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Component
public class FacturaPdfGenerator {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font LETRA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 28);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final Font NEGRITA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);

    private final EmisorProperties emisor;

    public FacturaPdfGenerator(EmisorProperties emisor) {
        this.emisor = emisor;
    }

    public byte[] generar(Factura f) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(encabezado(f));
            doc.add(espacio());
            doc.add(datosComprobante(f));
            doc.add(espacio());
            doc.add(datosCliente(f));
            doc.add(espacio());
            doc.add(tablaItems(f));
            doc.add(espacio());
            doc.add(totales(f));
            doc.add(espacio());
            doc.add(pieCae(f));

            doc.close();
            return out.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF de la factura", e);
        }
    }

    private PdfPTable encabezado(Factura f) {
        PdfPTable t = new PdfPTable(new float[]{6, 1, 6});
        t.setWidthPercentage(100);

        PdfPCell izq = new PdfPCell();
        izq.setBorder(PdfPCell.NO_BORDER);
        izq.addElement(new Paragraph(emisor.getRazonSocial(), TITULO));
        izq.addElement(new Paragraph("CUIT: " + emisor.getCuit(), NORMAL));
        izq.addElement(new Paragraph("Ing. Brutos: " + emisor.getIngresosBrutos(), NORMAL));
        izq.addElement(new Paragraph("Inicio actividades: " + emisor.getInicioActividades(), NORMAL));
        izq.addElement(new Paragraph(emisor.getDomicilio(), NORMAL));
        t.addCell(izq);

        PdfPCell letra = new PdfPCell(new Phrase(String.valueOf(f.getTipoComprobante().getLetra()), LETRA));
        letra.setHorizontalAlignment(Element.ALIGN_CENTER);
        letra.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(letra);

        PdfPCell der = new PdfPCell();
        der.setBorder(PdfPCell.NO_BORDER);
        der.addElement(new Paragraph(f.getTipoComprobante().name().replace('_', ' '), TITULO));
        der.addElement(new Paragraph("Cod. " + f.getTipoComprobante().getCodigoAfip(), NORMAL));
        der.addElement(new Paragraph("N. " + f.numeroFormateado(), NEGRITA));
        der.addElement(new Paragraph("Fecha: " + f.getFechaEmision().format(FECHA), NORMAL));
        t.addCell(der);
        return t;
    }

    private PdfPTable datosComprobante(Factura f) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell(new Phrase(
                "Comprobante autorizado - Punto de venta " + String.format("%04d", f.getPuntoDeVenta())
                        + "  |  Origen pedido: " + f.getPedidoId(), NORMAL));
        c.setBackgroundColor(new java.awt.Color(235, 235, 235));
        t.addCell(c);
        return t;
    }

    private PdfPTable datosCliente(Factura f) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell();
        c.addElement(new Paragraph("Cliente: " + f.getCliente().getRazonSocial(), NEGRITA));
        c.addElement(new Paragraph("CUIT/DNI: " + f.getCliente().getCuit()
                + "   Condicion IVA: " + f.getCliente().getCondicionIva(), NORMAL));
        if (f.getCliente().getDomicilio() != null) {
            c.addElement(new Paragraph("Domicilio: " + f.getCliente().getDomicilio(), NORMAL));
        }
        t.addCell(c);
        return t;
    }

    private PdfPTable tablaItems(Factura f) {
        PdfPTable t = new PdfPTable(new float[]{5, 1.2f, 1.8f, 1.2f, 2f});
        t.setWidthPercentage(100);
        cabecera(t, "Descripcion", "Cant.", "P. Unit.", "IVA %", "Neto");
        for (LineaFactura l : f.getLineas()) {
            t.addCell(celda(l.getDescripcion(), Element.ALIGN_LEFT));
            t.addCell(celda(l.getCantidad().stripTrailingZeros().toPlainString(), Element.ALIGN_RIGHT));
            t.addCell(celda(monto(l.getPrecioUnitarioNeto()), Element.ALIGN_RIGHT));
            t.addCell(celda(l.getAlicuotaIva().getPorcentaje().toPlainString(), Element.ALIGN_RIGHT));
            t.addCell(celda(monto(l.getImporteNeto()), Element.ALIGN_RIGHT));
        }
        return t;
    }

    private PdfPTable totales(Factura f) {
        PdfPTable t = new PdfPTable(new float[]{7, 3});
        t.setWidthPercentage(100);
        boolean discrimina = f.getTipoComprobante().discriminaIva();

        filaTotal(t, "Importe neto gravado", monto(f.getImporteNeto()), false);
        if (discrimina) {
            for (SubtotalIvaFactura s : f.getSubtotalesIva()) {
                filaTotal(t, "IVA " + s.getAlicuotaIva().getPorcentaje().toPlainString() + "%",
                        monto(s.getImporteIva()), false);
            }
        }
        filaTotal(t, "TOTAL", monto(f.getImporteTotal()), true);
        return t;
    }

    private PdfPTable pieCae(Factura f) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell();
        c.addElement(new Paragraph("CAE N.: " + f.getCae().getCodigo(), NEGRITA));
        c.addElement(new Paragraph("Fecha Vto. CAE: " + f.getCae().getVencimiento().format(FECHA), NORMAL));
        t.addCell(c);
        return t;
    }

    private void cabecera(PdfPTable t, String... titulos) {
        for (String s : titulos) {
            PdfPCell c = new PdfPCell(new Phrase(s, NEGRITA));
            c.setBackgroundColor(new java.awt.Color(220, 220, 220));
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            t.addCell(c);
        }
    }

    private PdfPCell celda(String texto, int alineacion) {
        PdfPCell c = new PdfPCell(new Phrase(texto, NORMAL));
        c.setHorizontalAlignment(alineacion);
        return c;
    }

    private void filaTotal(PdfPTable t, String etiqueta, String valor, boolean fuerte) {
        Font f = fuerte ? NEGRITA : NORMAL;
        PdfPCell e = new PdfPCell(new Phrase(etiqueta, f));
        e.setHorizontalAlignment(Element.ALIGN_RIGHT);
        PdfPCell v = new PdfPCell(new Phrase("$ " + valor, f));
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(e);
        t.addCell(v);
    }

    private static String monto(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private Paragraph espacio() {
        return new Paragraph(" ", NORMAL);
    }
}
