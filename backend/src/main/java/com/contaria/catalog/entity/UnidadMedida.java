package com.contaria.catalog.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "unidades_medida")
public class UnidadMedida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @Column(nullable = false, unique = true, length = 15)
    private String abreviatura;

    @Column(name = "permite_decimales", nullable = false)
    private boolean permiteDecimales = false;

    @Column(nullable = false)
    private boolean activo = true;

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getAbreviatura() { return abreviatura; }
    public void setAbreviatura(String abreviatura) { this.abreviatura = abreviatura; }
    public boolean isPermiteDecimales() { return permiteDecimales; }
    public void setPermiteDecimales(boolean permiteDecimales) { this.permiteDecimales = permiteDecimales; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
