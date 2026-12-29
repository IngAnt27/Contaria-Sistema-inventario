package com.contaria.security.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    public record SucursalSimple(Long id, String codigo, String nombre) {}
    public record RolSimple(Long id, String nombre) {}

    public record UsuarioItemResponse(
        Long id,
        String nombreCompleto,
        String username,
        String email,
        String rol,
        boolean activo,
        List<Long> sucursalIds,
        List<String> sucursalNombres
    ) {}

    public record CatalogosResponse(
        List<RolSimple> roles,
        List<SucursalSimple> sucursales
    ) {}

    public record CrearUsuarioRequest(
        @NotBlank String nombreCompleto,
        @NotBlank String username,
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank String rol,
        @NotEmpty List<Long> sucursalIds
    ) {}

    public record ActualizarUsuarioRequest(
        @NotBlank String nombreCompleto,
        @NotBlank @Email String email,
        String password,
        @NotBlank String rol,
        boolean activo,
        @NotEmpty List<Long> sucursalIds
    ) {}

    @GetMapping("/catalogos")
    public CatalogosResponse obtenerCatalogos() {
        List<RolSimple> roles = jdbc.query(
            "SELECT id, nombre FROM roles ORDER BY id",
            (rs, i) -> new RolSimple(rs.getLong("id"), rs.getString("nombre"))
        );
        List<SucursalSimple> sucursales = jdbc.query(
            "SELECT id, codigo, nombre FROM sucursales WHERE activo = TRUE ORDER BY id",
            (rs, i) -> new SucursalSimple(rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre"))
        );
        return new CatalogosResponse(roles, sucursales);
    }

    @GetMapping
    public List<UsuarioItemResponse> listar() {
        var rows = jdbc.queryForList(
            """
            SELECT u.id, u.nombre_completo, u.username, u.email, r.nombre AS rol, u.activo
            FROM usuarios u
            INNER JOIN roles r ON r.id = u.rol_id
            ORDER BY u.id
            """
        );

        return rows.stream().map(row -> {
            Long uid = ((Number) row.get("id")).longValue();
            List<SucursalSimple> sucs = jdbc.query(
                """
                SELECT s.id, s.codigo, s.nombre
                FROM usuario_sucursales us
                INNER JOIN sucursales s ON s.id = us.sucursal_id
                WHERE us.usuario_id = ?
                ORDER BY s.id
                """,
                (rs, i) -> new SucursalSimple(rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre")),
                uid
            );
            return new UsuarioItemResponse(
                uid,
                (String) row.get("nombre_completo"),
                (String) row.get("username"),
                (String) row.get("email"),
                (String) row.get("rol"),
                Boolean.TRUE.equals(row.get("activo")),
                sucs.stream().map(SucursalSimple::id).toList(),
                sucs.stream().map(SucursalSimple::nombre).toList()
            );
        }).toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Object> crear(@Valid @RequestBody CrearUsuarioRequest req) {
        Long rolId = buscarRolId(req.rol());
        String hash = passwordEncoder.encode(req.password());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                    """
                    INSERT INTO usuarios (nombre_completo, username, email, password_hash, rol_id, activo)
                    VALUES (?, ?, ?, ?, ?, TRUE)
                    """,
                    new String[] { "id" }
                );
                ps.setString(1, req.nombreCompleto().trim());
                ps.setString(2, req.username().trim().toLowerCase());
                ps.setString(3, req.email().trim().toLowerCase());
                ps.setString(4, hash);
                ps.setLong(5, rolId);
                return ps;
            }, keyHolder);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El username o correo electrónico ya está registrado."
            );
        }

        Long nuevoId = keyHolder.getKey() != null ? keyHolder.getKey().longValue() : null;
        if (nuevoId != null) {
            reemplazarSucursales(nuevoId, req.sucursalIds());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", nuevoId));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> actualizar(
        @PathVariable Long id,
        @Valid @RequestBody ActualizarUsuarioRequest req,
        Authentication auth
    ) {
        String usernameActual = jdbc.query(
            "SELECT username FROM usuarios WHERE id = ?",
            rs -> rs.next() ? rs.getString("username") : null,
            id
        );
        if (usernameActual == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado.");
        }

        boolean esMismoUsuario = auth != null && usernameActual.equalsIgnoreCase(auth.getName());
        if (esMismoUsuario) {
            if (!req.activo()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes desactivar tu propia cuenta de administrador."
                );
            }
            if (!"ADMIN".equalsIgnoreCase(req.rol())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes quitarte el rol ADMIN a ti mismo."
                );
            }
        }

        Long rolId = buscarRolId(req.rol());

        try {
            if (req.password() != null && !req.password().isBlank()) {
                String hash = passwordEncoder.encode(req.password());
                jdbc.update(
                    """
                    UPDATE usuarios
                    SET nombre_completo = ?, email = ?, password_hash = ?, rol_id = ?, activo = ?
                    WHERE id = ?
                    """,
                    req.nombreCompleto().trim(),
                    req.email().trim().toLowerCase(),
                    hash,
                    rolId,
                    req.activo(),
                    id
                );
            } else {
                jdbc.update(
                    """
                    UPDATE usuarios
                    SET nombre_completo = ?, email = ?, rol_id = ?, activo = ?
                    WHERE id = ?
                    """,
                    req.nombreCompleto().trim(),
                    req.email().trim().toLowerCase(),
                    rolId,
                    req.activo(),
                    id
                );
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El correo electrónico ya está en uso por otro usuario."
            );
        }

        reemplazarSucursales(id, req.sucursalIds());
        return ResponseEntity.noContent().build();
    }

    private Long buscarRolId(String rolNombre) {
        Long rolId = jdbc.query(
            "SELECT id FROM roles WHERE UPPER(nombre) = UPPER(?)",
            rs -> rs.next() ? rs.getLong("id") : null,
            rolNombre.trim()
        );
        if (rolId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inválido: " + rolNombre);
        }
        return rolId;
    }

    private void reemplazarSucursales(Long usuarioId, List<Long> sucursalIds) {
        jdbc.update("DELETE FROM usuario_sucursales WHERE usuario_id = ?", usuarioId);
        for (Long sucId : sucursalIds.stream().distinct().toList()) {
            jdbc.update(
                "INSERT INTO usuario_sucursales (usuario_id, sucursal_id) VALUES (?, ?)",
                usuarioId,
                sucId
            );
        }
    }
}
