package com.contaria.security.controller;

import com.contaria.security.dto.*;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.UsuarioRepository;
import com.contaria.security.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
        UsuarioRepository usuarioRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        Usuario usuario = usuarioRepository.findByUsername(request.username())
            .filter(Usuario::isActivo)
            .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas"));

        String token = jwtService.generarToken(usuario);
        return ResponseEntity.ok(new LoginResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            mapearUsuario(usuario)
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioInfoDto> me(Authentication authentication) {
        Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        return ResponseEntity.ok(mapearUsuario(usuario));
    }

    private UsuarioInfoDto mapearUsuario(Usuario u) {
        var sucursales = u.getSucursales().stream()
            .map(s -> new SucursalDto(s.getId(), s.getCodigo(), s.getNombre()))
            .toList();

        return new UsuarioInfoDto(
            u.getId(),
            u.getUsername(),
            u.getNombreCompleto(),
            u.getRol().getNombre(),
            sucursales
        );
    }
}
