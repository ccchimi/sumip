package com.sumip.contabilidad.config;

import com.sumip.common.domain.CondicionIva;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sumip.emisor")
public class EmisorProperties {
    private String razonSocial = "Sumip Demo S.A.";

    private String cuit = "30711111118";

    private CondicionIva condicionIva = CondicionIva.RESPONSABLE_INSCRIPTO;

    private String domicilio = "Av. Siempreviva 742, CABA";

    private String ingresosBrutos = "901-123456-7";

    private String inicioActividades = "01/01/2020";

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getCuit() {
        return cuit;
    }

    public void setCuit(String cuit) {
        this.cuit = cuit;
    }

    public CondicionIva getCondicionIva() {
        return condicionIva;
    }

    public void setCondicionIva(CondicionIva condicionIva) {
        this.condicionIva = condicionIva;
    }

    public String getDomicilio() {
        return domicilio;
    }

    public void setDomicilio(String domicilio) {
        this.domicilio = domicilio;
    }

    public String getIngresosBrutos() {
        return ingresosBrutos;
    }

    public void setIngresosBrutos(String ingresosBrutos) {
        this.ingresosBrutos = ingresosBrutos;
    }

    public String getInicioActividades() {
        return inicioActividades;
    }

    public void setInicioActividades(String inicioActividades) {
        this.inicioActividades = inicioActividades;
    }
}
