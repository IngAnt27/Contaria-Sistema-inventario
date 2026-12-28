package com.contaria.cash.entity;

import com.contaria.security.entity.Usuario;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "turnos_caja")
public class TurnoCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caja_id", nullable = false)
    private Caja caja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_apertura", nullable = false, updatable = false)
    private OffsetDateTime fechaApertura = OffsetDateTime.now();

    @Column(name = "monto_apertura", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoApertura = BigDecimal.ZERO;

    @Column(name = "fecha_cierre")
    private OffsetDateTime fechaCierre;

    @Column(name = "monto_esperado", precision = 12, scale = 2)
    private BigDecimal montoCierreEsperado;

    @Column(name = "monto_contado", precision = 12, scale = 2)
    private BigDecimal montoCierreDeclarado;

    @Column(precision = 12, scale = 2)
    private BigDecimal diferencia;

    @Column(nullable = false, length = 20)
    private String estado = "ABIERTA";

    @Column(name = "observacion_cierre", columnDefinition = "text")
    private String observaciones;

    public Long getId() { return id; }
    public Caja getCaja() { return caja; }
    public void setCaja(Caja caja) { this.caja = caja; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public OffsetDateTime getFechaApertura() { return fechaApertura; }
    public OffsetDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(OffsetDateTime fechaCierre) { this.fechaCierre = fechaCierre; }
    public BigDecimal getMontoApertura() { return montoApertura; }
    public void setMontoApertura(BigDecimal montoApertura) { this.montoApertura = montoApertura; }
    public BigDecimal getMontoCierreEsperado() { return montoCierreEsperado; }
    public void setMontoCierreEsperado(BigDecimal montoCierreEsperado) { this.montoCierreEsperado = montoCierreEsperado; }
    public BigDecimal getMontoCierreDeclarado() { return montoCierreDeclarado; }
    public void setMontoCierreDeclarado(BigDecimal montoCierreDeclarado) { this.montoCierreDeclarado = montoCierreDeclarado; }
    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
