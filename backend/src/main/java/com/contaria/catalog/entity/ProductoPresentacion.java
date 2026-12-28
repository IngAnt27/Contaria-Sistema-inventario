package com.contaria.catalog.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "producto_presentaciones")
public class ProductoPresentacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_medida_id", nullable = false)
    private UnidadMedida unidadMedida;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "codigo_barras", unique = true, length = 64)
    private String codigoBarras;

    @Column(name = "factor_conversion", nullable = false, precision = 14, scale = 4)
    private BigDecimal factorConversion = BigDecimal.ONE;

    @Column(name = "es_default_venta", nullable = false)
    private boolean esDefaultVenta = false;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "presentacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PresentacionPrecio> precios = new ArrayList<>();

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public UnidadMedida getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(UnidadMedida unidadMedida) { this.unidadMedida = unidadMedida; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }
    public BigDecimal getFactorConversion() { return factorConversion; }
    public void setFactorConversion(BigDecimal factorConversion) { this.factorConversion = factorConversion; }
    public boolean isEsDefaultVenta() { return esDefaultVenta; }
    public void setEsDefaultVenta(boolean esDefaultVenta) { this.esDefaultVenta = esDefaultVenta; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public List<PresentacionPrecio> getPrecios() { return precios; }
}
