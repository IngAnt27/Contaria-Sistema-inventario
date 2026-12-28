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

    @Column(name = "razon_social", length = 150)
    private String razonSocial;

    @Column(length = 25)
    private String nit;

    @Column(columnDefinition = "text")
    private String direccion;

    @Column(name = "moneda_codigo", nullable = false, length = 10)
    private String monedaCodigo = "GTQ";

    @Column(name = "moneda_simbolo", nullable = false, length = 5)
    private String monedaSimbolo = "Q";

    @Column(name = "regimen_tributario", nullable = false, length = 30)
    private String regimenTributario = "GENERAL_12";

    @Column(name = "porcentaje_iva", nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentajeIva = new BigDecimal("12.00");

    @Column(name = "formato_ticket", nullable = false, length = 30)
    private String formatoTicket = "TERMICA_80MM";

    @Column(name = "pie_ticket", columnDefinition = "text")
    private String pieTicket;

    public Long getId() { return id; }
    public String getNombreComercial() { return nombreComercial; }
    public String getRazonSocial() { return razonSocial; }
    public String getNit() { return nit; }
    public String getDireccion() { return direccion; }
    public String getMonedaCodigo() { return monedaCodigo; }
    public String getMonedaSimbolo() { return monedaSimbolo; }
    public String getRegimenTributario() { return regimenTributario; }
    public BigDecimal getPorcentajeIva() { return porcentajeIva; }
    public String getFormatoTicket() { return formatoTicket; }
    public String getPieTicket() { return pieTicket; }
}
