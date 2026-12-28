package com.contaria.pos.entity;

import com.contaria.catalog.entity.Producto;
import com.contaria.catalog.entity.ProductoPresentacion;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "venta_detalles")
public class VentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "presentacion_id", nullable = false)
    private ProductoPresentacion presentacion;

    @Column(name = "cantidad_presentacion", nullable = false, precision = 14, scale = 4)
    private BigDecimal cantidadPresentacion;

    @Column(name = "cantidad_base", nullable = false, precision = 14, scale = 4)
    private BigDecimal cantidadBase;

    @Column(name = "precio_unitario_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitarioFinal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal descuento = BigDecimal.ZERO;

    @Column(name = "base_imponible", nullable = false, precision = 12, scale = 2)
    private BigDecimal baseImponible;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal impuesto;

    @Column(name = "subtotal_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalFinal;

    public Long getId() { return id; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public ProductoPresentacion getPresentacion() { return presentacion; }
    public void setPresentacion(ProductoPresentacion presentacion) { this.presentacion = presentacion; }
    public BigDecimal getCantidadPresentacion() { return cantidadPresentacion; }
    public void setCantidadPresentacion(BigDecimal cantidadPresentacion) { this.cantidadPresentacion = cantidadPresentacion; }
    public BigDecimal getCantidadBase() { return cantidadBase; }
    public void setCantidadBase(BigDecimal cantidadBase) { this.cantidadBase = cantidadBase; }
    public BigDecimal getPrecioUnitarioFinal() { return precioUnitarioFinal; }
    public void setPrecioUnitarioFinal(BigDecimal precioUnitarioFinal) { this.precioUnitarioFinal = precioUnitarioFinal; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public BigDecimal getBaseImponible() { return baseImponible; }
    public void setBaseImponible(BigDecimal baseImponible) { this.baseImponible = baseImponible; }
    public BigDecimal getImpuesto() { return impuesto; }
    public void setImpuesto(BigDecimal impuesto) { this.impuesto = impuesto; }
    public BigDecimal getSubtotalFinal() { return subtotalFinal; }
    public void setSubtotalFinal(BigDecimal subtotalFinal) { this.subtotalFinal = subtotalFinal; }
}
