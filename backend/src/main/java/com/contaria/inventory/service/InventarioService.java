package com.contaria.inventory.service;

import com.contaria.catalog.entity.Producto;
import com.contaria.catalog.repository.ProductoRepository;
import com.contaria.config.entity.Sucursal;
import com.contaria.config.repository.SucursalRepository;
import com.contaria.inventory.dto.InventarioDtos.*;
import com.contaria.inventory.entity.InventarioMovimiento;
import com.contaria.inventory.entity.InventarioSaldo;
import com.contaria.inventory.entity.InventarioSaldoId;
import com.contaria.inventory.repository.InventarioMovimientoRepository;
import com.contaria.inventory.repository.InventarioSaldoRepository;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
public class InventarioService {

    private static final Set<String> TIPOS_ENTRADA = Set.of(
        "COMPRA", "AJUSTE_ENTRADA", "TRASLADO_ENTRADA", "ANULACION_VENTA"
    );

    private final InventarioSaldoRepository saldoRepo;
    private final InventarioMovimientoRepository movimientoRepo;
    private final SucursalRepository sucursalRepo;
    private final ProductoRepository productoRepo;
    private final UsuarioRepository usuarioRepo;

    public InventarioService(
        InventarioSaldoRepository saldoRepo,
        InventarioMovimientoRepository movimientoRepo,
        SucursalRepository sucursalRepo,
        ProductoRepository productoRepo,
        UsuarioRepository usuarioRepo
    ) {
        this.saldoRepo = saldoRepo;
        this.movimientoRepo = movimientoRepo;
        this.sucursalRepo = sucursalRepo;
        this.productoRepo = productoRepo;
        this.usuarioRepo = usuarioRepo;
    }

    @Transactional(readOnly = true)
    public List<SaldoResponse> listarSaldos(Long sucursalId, boolean soloBajoMinimo) {
        return saldoRepo.findBySucursalIdActivos(sucursalId).stream()
            .map(s -> {
                Producto p = s.getProducto();
                boolean bajo = s.getStockActual().compareTo(p.getStockMinimo()) <= 0;
                return new SaldoResponse(
                    sucursalId,
                    p.getId(),
                    p.getSku(),
                    p.getNombre(),
                    p.getUnidadBase().getAbreviatura(),
                    s.getStockActual(),
                    p.getStockMinimo(),
                    p.getCostoPromedio(),
                    bajo
                );
            })
            .filter(r -> !soloBajoMinimo || r.bajoMinimo())
            .toList();
    }

    @Transactional(readOnly = true)
    public List<KardexItemResponse> consultarKardex(Long sucursalId, Long productoId) {
        return movimientoRepo.findKardex(sucursalId, productoId).stream()
            .map(this::mapearMovimiento)
            .toList();
    }

    @Transactional
    public KardexItemResponse registrarAjuste(AjusteRequest req, String username) {
        BigDecimal costo = req.costoUnitario() != null ? req.costoUnitario() : BigDecimal.ZERO;
        InventarioMovimiento mov = registrarMovimiento(
            req.sucursalId(),
            req.productoId(),
            req.tipo(),
            req.cantidadBase(),
            costo,
            "AJUSTE",
            null,
            req.observacion(),
            username
        );
        return mapearMovimiento(mov);
    }

    @Transactional
    public List<KardexItemResponse> registrarTraslado(TrasladoRequest req, String username) {
        if (req.sucursalOrigenId().equals(req.sucursalDestinoId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sucursal origen y destino deben ser distintas");
        }

        Producto producto = productoRepo.findByIdAndActivoTrue(req.productoId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        BigDecimal costoActual = producto.getCostoPromedio();
        String obs = req.observacion() != null ? req.observacion() : "Traslado entre sucursales";

        InventarioMovimiento salida = registrarMovimiento(
            req.sucursalOrigenId(), req.productoId(), "TRASLADO_SALIDA",
            req.cantidadBase(), costoActual, "TRASLADO", req.sucursalDestinoId(), obs, username
        );

        InventarioMovimiento entrada = registrarMovimiento(
            req.sucursalDestinoId(), req.productoId(), "TRASLADO_ENTRADA",
            req.cantidadBase(), costoActual, "TRASLADO", req.sucursalOrigenId(), obs, username
        );

        return List.of(mapearMovimiento(salida), mapearMovimiento(entrada));
    }

    /**
     * Motor central reutilizable por Ajustes, Traslados, Compras y POS.
     */
    @Transactional
    public InventarioMovimiento registrarMovimiento(
        Long sucursalId,
        Long productoId,
        String tipo,
        BigDecimal cantidadBase,
        BigDecimal costoUnitario,
        String referenciaTipo,
        Long referenciaId,
        String observacion,
        String username
    ) {
        if (cantidadBase == null || cantidadBase.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a cero");
        }

        Sucursal sucursal = sucursalRepo.findById(sucursalId)
            .filter(Sucursal::isActivo)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no encontrada o inactiva"));

        Producto producto = productoRepo.findByIdAndActivoTrue(productoId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado o inactivo"));

        Usuario usuario = usuarioRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        boolean esEntrada = TIPOS_ENTRADA.contains(tipo);
        BigDecimal costoAplicado = costoUnitario != null ? costoUnitario : BigDecimal.ZERO;

        // Recalcular costo promedio ponderado antes de sumar el nuevo stock
        if (("COMPRA".equals(tipo) || "AJUSTE_ENTRADA".equals(tipo))
            && costoAplicado.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal stockTotalAnterior = saldoRepo.sumStockTotalByProductoId(productoId);
            BigDecimal valorAnterior = stockTotalAnterior.multiply(producto.getCostoPromedio());
            BigDecimal valorEntrada = cantidadBase.multiply(costoAplicado);
            BigDecimal stockTotalNuevo = stockTotalAnterior.add(cantidadBase);
            BigDecimal nuevoCosto = valorAnterior.add(valorEntrada)
                .divide(stockTotalNuevo, 4, RoundingMode.HALF_UP);
            producto.setCostoPromedio(nuevoCosto);
            producto.setActualizadoEn(OffsetDateTime.now());
            productoRepo.save(producto);
        }

        InventarioSaldo saldo = saldoRepo.findForUpdate(sucursalId, productoId)
            .orElseGet(() -> {
                InventarioSaldo nuevo = new InventarioSaldo();
                nuevo.setId(new InventarioSaldoId(sucursalId, productoId));
                nuevo.setSucursal(sucursal);
                nuevo.setProducto(producto);
                nuevo.setStockActual(BigDecimal.ZERO);
                return nuevo;
            });

        BigDecimal stockAnterior = saldo.getStockActual();
        BigDecimal stockResultante = esEntrada
            ? stockAnterior.add(cantidadBase)
            : stockAnterior.subtract(cantidadBase);

        if (stockResultante.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Stock insuficiente para '" + producto.getNombre() + "'. Disponible: " + stockAnterior
            );
        }

        saldo.setStockActual(stockResultante);
        saldo.setActualizadoEn(OffsetDateTime.now());
        saldoRepo.save(saldo);

        InventarioMovimiento mov = new InventarioMovimiento();
        mov.setSucursal(sucursal);
        mov.setProducto(producto);
        mov.setTipo(tipo);
        mov.setCantidadBase(cantidadBase);
        mov.setStockAnterior(stockAnterior);
        mov.setStockResultante(stockResultante);
        mov.setCostoUnitario(costoAplicado);
        mov.setReferenciaTipo(referenciaTipo);
        mov.setReferenciaId(referenciaId);
        mov.setObservacion(observacion);
        mov.setUsuario(usuario);

        return movimientoRepo.save(mov);
    }

    private KardexItemResponse mapearMovimiento(InventarioMovimiento m) {
        return new KardexItemResponse(
            m.getId(),
            m.getTipo(),
            m.getCantidadBase(),
            m.getStockAnterior(),
            m.getStockResultante(),
            m.getCostoUnitario(),
            m.getReferenciaTipo(),
            m.getReferenciaId(),
            m.getObservacion(),
            m.getUsuario().getUsername(),
            m.getCreadoEn()
        );
    }
}
