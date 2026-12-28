package com.contaria.security.config;

import com.contaria.config.repository.SucursalRepository;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.RolRepository;
import com.contaria.security.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AdminBootstrapSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final SucursalRepository sucursalRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapSeeder(
        UsuarioRepository usuarioRepository,
        RolRepository rolRepository,
        SucursalRepository sucursalRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.sucursalRepository = sucursalRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.existsByUsername("admin")) {
            return;
        }

        var rolAdmin = rolRepository.findByNombre("ADMIN")
            .orElseThrow(() -> new IllegalStateException("Rol ADMIN no encontrado"));
        var casaMatriz = sucursalRepository.findByCodigo("SUC-01")
            .orElseThrow(() -> new IllegalStateException("Sucursal SUC-01 no encontrada"));

        Usuario admin = new Usuario();
        admin.setNombreCompleto("Administrador Contaria");
        admin.setUsername("admin");
        admin.setEmail("admin@contaria.local");
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setRol(rolAdmin);
        admin.setSucursales(Set.of(casaMatriz));
        admin.setActivo(true);

        usuarioRepository.save(admin);
    }
}
