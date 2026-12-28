package com.contaria.purchases.entity;

import com.contaria.catalog.entity.Producto;
import com.contaria.catalog.entity.ProductoPresentacion;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "compra_detalles")
public class CompraDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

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

    @Column(name = "costo_unitario_presentacion", nullable = false, precision = 14, scale = 4)
    private BigDecimal costoUnitarioPresentacion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    public Long getId() { return id; }
    public Compra getCompra() { return compra; }
    public void setCompra(Compra compra) { this.compra = compra; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public ProductoPresentacion getPresentacion() { return presentacion; }
    public void setPresentacion(ProductoPresentacion presentacion) { this.presentacion = presentacion; }
    public BigDecimal getCantidadPresentacion() { return cantidadPresentacion; }
    public void setCantidadPresentacion(BigDecimal cantidadPresentacion) { this.cantidadPresentacion = cantidadPresentacion; }
    public BigDecimal getCantidadBase() { return cantidadBase; }
    public void setCantidadBase(BigDecimal cantidadBase) { this.cantidadBase = cantidadBase; }
    public BigDecimal getCostoUnitarioPresentacion() { return costoUnitarioPresentacion; }
    public void setCostoUnitarioPresentacion(BigDecimal costoUnitarioPresentacion) { this.costoUnitarioPresentacion = costoUnitarioPresentacion; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
