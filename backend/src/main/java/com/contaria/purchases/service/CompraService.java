package com.contaria.purchases.service;

import com.contaria.catalog.entity.ProductoPresentacion;
import com.contaria.catalog.repository.ProductoPresentacionRepository;
import com.contaria.config.entity.Sucursal;
import com.contaria.config.repository.SucursalRepository;
import com.contaria.inventory.service.InventarioService;
import com.contaria.parties.entity.Proveedor;
import com.contaria.parties.repository.ProveedorRepository;
import com.contaria.purchases.dto.CompraDtos.*;
import com.contaria.purchases.entity.Compra;
import com.contaria.purchases.entity.CompraDetalle;
import com.contaria.purchases.repository.CompraRepository;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CompraService {

    private final CompraRepository compraRepo;
    private final SucursalRepository sucursalRepo;
    private final ProveedorRepository proveedorRepo;
    private final UsuarioRepository usuarioRepo;
    private final ProductoPresentacionRepository presentacionRepo;
    private final InventarioService inventarioService;

    public CompraService(
        CompraRepository compraRepo,
        SucursalRepository sucursalRepo,
        ProveedorRepository proveedorRepo,
        UsuarioRepository usuarioRepo,
        ProductoPresentacionRepository presentacionRepo,
        InventarioService inventarioService
    ) {
        this.compraRepo = compraRepo;
        this.sucursalRepo = sucursalRepo;
        this.proveedorRepo = proveedorRepo;
        this.usuarioRepo = usuarioRepo;
        this.presentacionRepo = presentacionRepo;
        this.inventarioService = inventarioService;
    }

    @Transactional(readOnly = true)
    public List<CompraResponse> listarPorSucursal(Long sucursalId) {
        return compraRepo.findBySucursalIdOrderByFechaDesc(sucursalId).stream()
            .map(this::mapearCompra)
            .toList();
    }

    @Transactional(readOnly = true)
    public CompraResponse obtenerPorId(Long id) {
        Compra c = compraRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compra no encontrada"));
        return mapearCompra(c);
    }

    @Transactional
    public CompraResponse registrarCompra(CompraCreateRequest req, String username) {
        Sucursal sucursal = sucursalRepo.findById(req.sucursalId())
            .filter(Sucursal::isActivo)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no encontrada o inactiva"));

        Proveedor proveedor = proveedorRepo.findByIdAndActivoTrue(req.proveedorId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));

        Usuario usuario = usuarioRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        Compra compra = new Compra();
        compra.setSucursal(sucursal);
        compra.setProveedor(proveedor);
        compra.setUsuario(usuario);
        compra.setNumeroDocumento(req.numeroDocumento());
        compra.setObservacion(req.observacion());
        compra.setEstado("COMPLETADA");

        BigDecimal total = BigDecimal.ZERO;

        for (CompraDetalleRequest item : req.detalles()) {
            ProductoPresentacion pres = presentacionRepo.findById(item.presentacionId())
                .filter(ProductoPresentacion::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Presentación no encontrada"));

            BigDecimal cantidadBase = item.cantidadPresentacion()
                .multiply(pres.getFactorConversion())
                .setScale(4, RoundingMode.HALF_UP);

            BigDecimal subtotal = item.cantidadPresentacion()
                .multiply(item.costoUnitarioPresentacion())
                .setScale(2, RoundingMode.HALF_UP);

            CompraDetalle det = new CompraDetalle();
            det.setCompra(compra);
            det.setProducto(pres.getProducto());
            det.setPresentacion(pres);
            det.setCantidadPresentacion(item.cantidadPresentacion());
            det.setCantidadBase(cantidadBase);
            det.setCostoUnitarioPresentacion(item.costoUnitarioPresentacion());
            det.setSubtotal(subtotal);

            compra.getDetalles().add(det);
            total = total.add(subtotal);
        }

        compra.setTotal(total);
        Compra guardada = compraRepo.save(compra);

        // Registrar cada línea en el Kardex (actualiza stock y costo promedio ponderado)
        for (CompraDetalle det : guardada.getDetalles()) {
            BigDecimal costoUnitarioBase = det.getCostoUnitarioPresentacion()
                .divide(det.getPresentacion().getFactorConversion(), 4, RoundingMode.HALF_UP);

            inventarioService.registrarMovimiento(
                sucursal.getId(),
                det.getProducto().getId(),
                "COMPRA",
                det.getCantidadBase(),
                costoUnitarioBase,
                "COMPRA",
                guardada.getId(),
                "Compra #" + guardada.getId() + (guardada.getNumeroDocumento() != null ? " (" + guardada.getNumeroDocumento() + ")" : ""),
                username
            );
        }

        return mapearCompra(guardada);
    }

    @Transactional
    public CompraResponse anularCompra(Long id, String username) {
        Compra compra = compraRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compra no encontrada"));

        if (!"COMPLETADA".equals(compra.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La compra ya se encuentra anulada");
        }

        compra.setEstado("ANULADA");
        compraRepo.save(compra);

        for (CompraDetalle det : compra.getDetalles()) {
            inventarioService.registrarMovimiento(
                compra.getSucursal().getId(),
                det.getProducto().getId(),
                "AJUSTE_SALIDA",
                det.getCantidadBase(),
                BigDecimal.ZERO,
                "ANULACION_COMPRA",
                compra.getId(),
                "Anulación de Compra #" + compra.getId(),
                username
            );
        }

        return mapearCompra(compra);
    }

    private CompraResponse mapearCompra(Compra c) {
        List<CompraDetalleResponse> detalles = c.getDetalles().stream()
            .map(d -> new CompraDetalleResponse(
                d.getId(),
                d.getProducto().getId(),
                d.getProducto().getSku(),
                d.getProducto().getNombre(),
                d.getPresentacion().getId(),
                d.getPresentacion().getNombre(),
                d.getCantidadPresentacion(),
                d.getCantidadBase(),
                d.getCostoUnitarioPresentacion(),
                d.getSubtotal()
            ))
            .toList();

        return new CompraResponse(
            c.getId(),
            c.getSucursal().getId(),
            c.getProveedor().getId(),
            c.getProveedor().getNombre(),
            c.getUsuario().getUsername(),
            c.getNumeroDocumento(),
            c.getFechaCompra(),
            c.getTotal(),
            c.getEstado(),
            c.getObservacion(),
            detalles
        );
    }
}
