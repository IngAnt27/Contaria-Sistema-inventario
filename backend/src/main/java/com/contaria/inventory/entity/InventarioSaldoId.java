package com.contaria.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class InventarioSaldoId implements Serializable {

    @Column(name = "sucursal_id", nullable = false)
    private Long sucursalId;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    public InventarioSaldoId() {}

    public InventarioSaldoId(Long sucursalId, Long productoId) {
        this.sucursalId = sucursalId;
        this.productoId = productoId;
    }

    public Long getSucursalId() { return sucursalId; }
    public void setSucursalId(Long sucursalId) { this.sucursalId = sucursalId; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof InventarioSaldoId that)) return false;
        return Objects.equals(sucursalId, that.sucursalId) && Objects.equals(productoId, that.productoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sucursalId, productoId);
    }
}
