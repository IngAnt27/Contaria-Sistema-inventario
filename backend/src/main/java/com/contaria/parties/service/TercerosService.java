package com.contaria.parties.service;

import com.contaria.catalog.entity.ListaPrecio;
import com.contaria.catalog.repository.ListaPrecioRepository;
import com.contaria.parties.dto.TercerosDtos.*;
import com.contaria.parties.entity.Cliente;
import com.contaria.parties.entity.Proveedor;
import com.contaria.parties.repository.ClienteRepository;
import com.contaria.parties.repository.ProveedorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TercerosService {

    private final ProveedorRepository proveedorRepo;
    private final ClienteRepository clienteRepo;
    private final ListaPrecioRepository listaPrecioRepo;

    public TercerosService(
        ProveedorRepository proveedorRepo,
        ClienteRepository clienteRepo,
        ListaPrecioRepository listaPrecioRepo
    ) {
        this.proveedorRepo = proveedorRepo;
        this.clienteRepo = clienteRepo;
        this.listaPrecioRepo = listaPrecioRepo;
    }

    // --- Proveedores ---
    @Transactional(readOnly = true)
    public List<ProveedorResponse> listarProveedores(String q) {
        return proveedorRepo.buscarActivos(q).stream()
            .map(this::mapearProveedor)
            .toList();
    }

    @Transactional
    public ProveedorResponse crearProveedor(ProveedorRequest req) {
        Proveedor p = new Proveedor();
        aplicarDatosProveedor(p, req);
        return mapearProveedor(proveedorRepo.save(p));
    }

    @Transactional
    public ProveedorResponse actualizarProveedor(Long id, ProveedorRequest req) {
        Proveedor p = proveedorRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
        aplicarDatosProveedor(p, req);
        return mapearProveedor(proveedorRepo.save(p));
    }

    @Transactional
    public void desactivarProveedor(Long id) {
        Proveedor p = proveedorRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
        p.setActivo(false);
        proveedorRepo.save(p);
    }

    // --- Clientes ---
    @Transactional(readOnly = true)
    public List<ClienteResponse> listarClientes(String q) {
        return clienteRepo.buscarActivos(q).stream()
            .map(this::mapearCliente)
            .toList();
    }

    @Transactional
    public ClienteResponse crearCliente(ClienteRequest req) {
        Cliente c = new Cliente();
        aplicarDatosCliente(c, req);
        return mapearCliente(clienteRepo.save(c));
    }

    @Transactional
    public ClienteResponse actualizarCliente(Long id, ClienteRequest req) {
        Cliente c = clienteRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        aplicarDatosCliente(c, req);
        return mapearCliente(clienteRepo.save(c));
    }

    @Transactional
    public void desactivarCliente(Long id) {
        Cliente c = clienteRepo.findByIdAndActivoTrue(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        c.setActivo(false);
        clienteRepo.save(c);
    }

    // --- Helpers ---
    private void aplicarDatosProveedor(Proveedor p, ProveedorRequest req) {
        p.setNit(req.nit() != null && !req.nit().isBlank() ? req.nit().trim() : "CF");
        p.setNombre(req.nombre().trim());
        p.setTelefono(req.telefono());
        p.setEmail(req.email());
        p.setDireccion(req.direccion());
    }

    private void aplicarDatosCliente(Cliente c, ClienteRequest req) {
        c.setNit(req.nit() != null && !req.nit().isBlank() ? req.nit().trim() : "CF");
        c.setNombre(req.nombre().trim());
        c.setTelefono(req.telefono());
        c.setEmail(req.email());
        c.setDireccion(req.direccion());
        if (req.listaPrecioId() != null) {
            ListaPrecio lista = listaPrecioRepo.findById(req.listaPrecioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lista de precios no encontrada"));
            c.setListaPrecio(lista);
        } else {
            c.setListaPrecio(null);
        }
    }

    private ProveedorResponse mapearProveedor(Proveedor p) {
        return new ProveedorResponse(
            p.getId(), p.getNit(), p.getNombre(), p.getTelefono(), p.getEmail(), p.getDireccion()
        );
    }

    private ClienteResponse mapearCliente(Cliente c) {
        return new ClienteResponse(
            c.getId(),
            c.getNit(),
            c.getNombre(),
            c.getTelefono(),
            c.getEmail(),
            c.getDireccion(),
            c.getListaPrecio() != null ? c.getListaPrecio().getId() : null,
            c.getListaPrecio() != null ? c.getListaPrecio().getNombre() : null
        );
    }
}
