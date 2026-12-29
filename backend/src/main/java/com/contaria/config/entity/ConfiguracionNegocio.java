package com.contaria.config.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "configuracion_negocio")
public class ConfiguracionNegocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_comercial", nullable = false, length = 150)
    private String nombreComercial;

    @Column(name = "razon_social", length = 200)
    private String razonSocial;

    @Column(nullable = false, length = 25)
    private String nit = "CF";

    @Column(columnDefinition = "text")
    private String direccion;

    @Column(length = 30)
    private String telefono;

    @Column(name = "moneda_codigo", nullable = false, length = 10)
    private String monedaCodigo = "GTQ";

    @Column(name = "moneda_simbolo", nullable = false, length = 5)
    private String monedaSimbolo = "Q";

    @Column(name = "regimen_tributario", nullable = false, length = 20)
    private String regimenTributario = "GENERAL_12";

    @Column(name = "porcentaje_iva", nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentajeIva = new BigDecimal("12.00");

    @Column(name = "formato_ticket", nullable = false, length = 20)
    private String formatoTicket = "TERMICA_80MM";

    @Column(name = "pie_ticket", columnDefinition = "text")
    private String pieTicket;

    public Long getId() { return id; }
    public String getNombreComercial() { return nombreComercial; }
    public void setNombreComercial(String nombreComercial) { this.nombreComercial = nombreComercial; }
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getNit() { return nit; }
    public void setNit(String nit) { this.nit = nit; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getMonedaCodigo() { return monedaCodigo; }
    public String getMonedaSimbolo() { return monedaSimbolo; }
    public String getRegimenTributario() { return regimenTributario; }
    public void setRegimenTributario(String regimenTributario) { this.regimenTributario = regimenTributario; }
    public BigDecimal getPorcentajeIva() { return porcentajeIva; }
    public void setPorcentajeIva(BigDecimal porcentajeIva) { this.porcentajeIva = porcentajeIva; }
    public String getFormatoTicket() { return formatoTicket; }
    public void setFormatoTicket(String formatoTicket) { this.formatoTicket = formatoTicket; }
    public String getPieTicket() { return pieTicket; }
    public void setPieTicket(String pieTicket) { this.pieTicket = pieTicket; }
}
