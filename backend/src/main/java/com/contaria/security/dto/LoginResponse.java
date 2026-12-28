package com.contaria.security.dto;

public record LoginResponse(
    String token,
    String tipo,
    long expiraEnMs,
    UsuarioInfoDto usuario
) {}
