package com.contaria.security.dto;

import java.util.List;

public record UsuarioInfoDto(
    Long id,
    String username,
    String nombreCompleto,
    String rol,
    List<SucursalDto> sucursales
) {}
