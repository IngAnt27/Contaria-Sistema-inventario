package com.contaria.catalog.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "listas_precios")
public class ListaPrecio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Column(name = "es_default", nullable = false)
    private boolean esDefault = false;

    @Column(nullable = false)
    private boolean activo = true;

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public boolean isEsDefault() { return esDefault; }
    public void setEsDefault(boolean esDefault) { this.esDefault = esDefault; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
