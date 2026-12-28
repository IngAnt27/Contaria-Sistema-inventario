package com.contaria.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class CatalogoDtos {

    private CatalogoDtos() {}

    // --- Catálogos auxiliares ---
    public record CategoriaRequest(
        @NotBlank String nombre,
        Long categoriaPadreId
    ) {}

    public record CategoriaResponse(
        Long id,
        String nombre,
        Long categoriaPadreId
    ) {}

    public record UnidadMedidaRequest(
        @NotBlank String nombre,
        @NotBlank String abreviatura,
        boolean permiteDecimales
    ) {}

    public record UnidadMedidaResponse(
        Long id,
        String nombre,
        String abreviatura,
        boolean permiteDecimales
    ) {}

    public record AtributoRequest(
        @NotBlank String codigo,
        @NotBlank String etiqueta,
        @NotBlank @Pattern(regexp = "TEXTO|NUMERO|LISTA|BOOLEANO") String tipoDato,
        List<String> opciones,
        boolean requerido
    ) {}

    public record AtributoResponse(
        Long id,
        String codigo,
        String etiqueta,
        String tipoDato,
        List<String> opciones,
        boolean requerido
    ) {}

    public record ListaPrecioRequest(
        @NotBlank String nombre,
        boolean esDefault
    ) {}

    public record ListaPrecioResponse(
        Long id,
        String nombre,
        boolean esDefault
    ) {}

    // --- Productos, Presentaciones y Precios ---
    public record PrecioRequest(
        @NotNull Long listaPrecioId,
        @NotNull @DecimalMin("0.00") BigDecimal precioFinal
    ) {}

    public record PrecioResponse(
        Long id,
        Long listaPrecioId,
        String listaPrecioNombre,
        BigDecimal precioFinal
    ) {}

    public record PresentacionRequest(
        @NotNull Long unidadMedidaId,
        @NotBlank String nombre,
        String codigoBarras,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal factorConversion,
        boolean esDefaultVenta,
        @Valid List<PrecioRequest> precios
    ) {}

    public record PresentacionResponse(
        Long id,
        Long unidadMedidaId,
        String unidadAbreviatura,
        String nombre,
        String codigoBarras,
        BigDecimal factorConversion,
        boolean esDefaultVenta,
        List<PrecioResponse> precios
    ) {}

    public record ProductoCreateRequest(
        @NotBlank String sku,
        @NotBlank String nombre,
        String descripcion,
        Long categoriaId,
        @NotNull Long unidadBaseId,
        BigDecimal stockMinimo,
        Map<String, Object> atributos,
        @NotEmpty @Valid List<PresentacionRequest> presentaciones
    ) {}

    public record ProductoUpdateRequest(
        @NotBlank String nombre,
        String descripcion,
        Long categoriaId,
        BigDecimal stockMinimo,
        Map<String, Object> atributos
    ) {}

    public record ProductoResponse(
        Long id,
        String sku,
        String nombre,
        String descripcion,
        Long categoriaId,
        String categoriaNombre,
        Long unidadBaseId,
        String unidadBaseAbreviatura,
        BigDecimal stockMinimo,
        BigDecimal costoPromedio,
        Map<String, Object> atributos,
        List<PresentacionResponse> presentaciones
    ) {}

    // --- Búsqueda rápida POS ---
    public record PosProductoItem(
        Long productoId,
        String sku,
        String productoNombre,
        Long presentacionId,
        String presentacionNombre,
        String codigoBarras,
        BigDecimal factorConversion,
        BigDecimal precioFinal
    ) {}
}
