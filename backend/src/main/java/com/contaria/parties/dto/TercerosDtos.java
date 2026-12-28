package com.contaria.parties.dto;

import jakarta.validation.constraints.NotBlank;

public final class TercerosDtos {

    private TercerosDtos() {}

    public record ProveedorRequest(
        String nit,
        @NotBlank String nombre,
        String telefono,
        String email,
        String direccion
    ) {}

    public record ProveedorResponse(
        Long id,
        String nit,
        String nombre,
        String telefono,
        String email,
        String direccion
    ) {}

    public record ClienteRequest(
        String nit,
        @NotBlank String nombre,
        String telefono,
        String email,
        String direccion,
        Long listaPrecioId
    ) {}

    public record ClienteResponse(
        Long id,
        String nit,
        String nombre,
        String telefono,
        String email,
        String direccion,
        Long listaPrecioId,
        String listaPrecioNombre
    ) {}
}
