package com.contaria.pos.entity;

import com.contaria.cash.entity.TurnoCaja;
import com.contaria.config.entity.Sucursal;
import com.contaria.parties.entity.Cliente;
import com.contaria.security.entity.Usuario;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_ticket", nullable = false, unique = true, length = 40)
    private String numeroTicket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sucursal_id", nullable = false)
    private Sucursal sucursal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_caja_id", nullable = false)
    private TurnoCaja turnoCaja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "subtotal_sin_impuesto", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalSinImpuesto = BigDecimal.ZERO;

    @Column(name = "impuesto_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal impuestoTotal = BigDecimal.ZERO;

    @Column(name = "descuento_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal descuentoTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String estado = "COMPLETADA";

    @Column(name = "fel_uuid", length = 100)
    private String felUuid;

    @Column(name = "fel_serie", length = 40)
    private String felSerie;

    @Column(name = "fel_numero", length = 40)
    private String felNumero;

    @Column(name = "fel_estado", nullable = false, length = 20)
    private String felEstado = "NO_APLICA";

    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn = OffsetDateTime.now();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaDetalle> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaPago> pagos = new ArrayList<>();

    public Long getId() { return id; }
    public String getNumeroTicket() { return numeroTicket; }
    public void setNumeroTicket(String numeroTicket) { this.numeroTicket = numeroTicket; }
    public Sucursal getSucursal() { return sucursal; }
    public void setSucursal(Sucursal sucursal) { this.sucursal = sucursal; }
    public TurnoCaja getTurnoCaja() { return turnoCaja; }
    public void setTurnoCaja(TurnoCaja turnoCaja) { this.turnoCaja = turnoCaja; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public BigDecimal getSubtotalSinImpuesto() { return subtotalSinImpuesto; }
    public void setSubtotalSinImpuesto(BigDecimal subtotalSinImpuesto) { this.subtotalSinImpuesto = subtotalSinImpuesto; }
    public BigDecimal getImpuestoTotal() { return impuestoTotal; }
    public void setImpuestoTotal(BigDecimal impuestoTotal) { this.impuestoTotal = impuestoTotal; }
    public BigDecimal getDescuentoTotal() { return descuentoTotal; }
    public void setDescuentoTotal(BigDecimal descuentoTotal) { this.descuentoTotal = descuentoTotal; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getFelUuid() { return felUuid; }
    public void setFelUuid(String felUuid) { this.felUuid = felUuid; }
    public String getFelSerie() { return felSerie; }
    public void setFelSerie(String felSerie) { this.felSerie = felSerie; }
    public String getFelNumero() { return felNumero; }
    public void setFelNumero(String felNumero) { this.felNumero = felNumero; }
    public String getFelEstado() { return felEstado; }
    public void setFelEstado(String felEstado) { this.felEstado = felEstado; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public List<VentaDetalle> getDetalles() { return detalles; }
    public List<VentaPago> getPagos() { return pagos; }
}
