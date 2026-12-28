package com.contaria.pos.service;

import com.contaria.cash.entity.TurnoCaja;
import com.contaria.cash.repository.TurnoCajaRepository;
import com.contaria.catalog.entity.ProductoPresentacion;
import com.contaria.catalog.repository.ProductoPresentacionRepository;
import com.contaria.config.entity.ConfiguracionNegocio;
import com.contaria.config.repository.ConfiguracionNegocioRepository;
import com.contaria.inventory.service.InventarioService;
import com.contaria.parties.entity.Cliente;
import com.contaria.parties.repository.ClienteRepository;
import com.contaria.pos.dto.PosDtos.*;
import com.contaria.pos.entity.Venta;
import com.contaria.pos.entity.VentaDetalle;
import com.contaria.pos.entity.VentaPago;
import com.contaria.pos.repository.VentaRepository;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class PosService {

    private final VentaRepository ventaRepo;
    private final TurnoCajaRepository turnoRepo;
    private final ClienteRepository clienteRepo;
    private final UsuarioRepository usuarioRepo;
    private final ProductoPresentacionRepository presentacionRepo;
    private final ConfiguracionNegocioRepository configRepo;
    private final InventarioService inventarioService;

    public PosService(
        VentaRepository ventaRepo,
        TurnoCajaRepository turnoRepo,
        ClienteRepository clienteRepo,
        UsuarioRepository usuarioRepo,
        ProductoPresentacionRepository presentacionRepo,
        ConfiguracionNegocioRepository configRepo,
        InventarioService inventarioService
    ) {
        this.ventaRepo = ventaRepo;
        this.turnoRepo = turnoRepo;
        this.clienteRepo = clienteRepo;
        this.usuarioRepo = usuarioRepo;
        this.presentacionRepo = presentacionRepo;
        this.configRepo = configRepo;
        this.inventarioService = inventarioService;
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> listarPorSucursal(Long sucursalId) {
        return ventaRepo.findBySucursalIdOrderByFechaDesc(sucursalId).stream()
            .map(this::mapearVenta)
            .toList();
    }

    @Transactional(readOnly = true)
    public VentaResponse obtenerPorId(Long id) {
        Venta v = ventaRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venta no encontrada"));
        return mapearVenta(v);
    }

    @Transactional
    public VentaResponse registrarVenta(VentaCreateRequest req, String username) {
        TurnoCaja turno = turnoRepo.findById(req.turnoCajaId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno de caja no encontrado"));

        if (!"ABIERTA".equals(turno.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno de caja no está abierto");
        }

        Cliente cliente = clienteRepo.findByIdAndActivoTrue(req.clienteId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));

        Usuario usuario = usuarioRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        ConfiguracionNegocio config = configRepo.findFirstByOrderByIdAsc().orElse(null);
        BigDecimal factorIva = BigDecimal.ONE;
        if (config != null
            && "GENERAL_12".equals(config.getRegimenTributario())
            && config.getPorcentajeIva().compareTo(BigDecimal.ZERO) > 0) {
            factorIva = BigDecimal.ONE.add(
                config.getPorcentajeIva().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP)
            );
        }

        Venta venta = new Venta();
        venta.setNumeroTicket("TMP-" + UUID.randomUUID().toString().substring(0, 12));
        venta.setSucursal(turno.getCaja().getSucursal());
        venta.setTurnoCaja(turno);
        venta.setCliente(cliente);
        venta.setUsuario(usuario);
        venta.setEstado("COMPLETADA");

        BigDecimal sumaLineas = BigDecimal.ZERO;

        for (VentaDetalleRequest item : req.detalles()) {
            ProductoPresentacion pres = presentacionRepo.findById(item.presentacionId())
                .filter(ProductoPresentacion::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Presentación no encontrada"));

            BigDecimal descuentoLinea = item.descuento() != null ? item.descuento() : BigDecimal.ZERO;
            BigDecimal brutoLinea = item.cantidadPresentacion().multiply(item.precioUnitario());
            BigDecimal subtotalLinea = brutoLinea.subtract(descuentoLinea).setScale(2, RoundingMode.HALF_UP);

            if (subtotalLinea.compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El descuento no puede superar el subtotal de la línea");
            }

            BigDecimal baseLinea = factorIva.compareTo(BigDecimal.ONE) > 0
                ? subtotalLinea.divide(factorIva, 2, RoundingMode.HALF_UP)
                : subtotalLinea;
            BigDecimal impLinea = subtotalLinea.subtract(baseLinea);

            BigDecimal cantidadBase = item.cantidadPresentacion()
                .multiply(pres.getFactorConversion())
                .setScale(4, RoundingMode.HALF_UP);

            VentaDetalle det = new VentaDetalle();
            det.setVenta(venta);
            det.setProducto(pres.getProducto());
            det.setPresentacion(pres);
            det.setCantidadPresentacion(item.cantidadPresentacion());
            det.setCantidadBase(cantidadBase);
            det.setPrecioUnitarioFinal(item.precioUnitario());
            det.setDescuento(descuentoLinea);
            det.setBaseImponible(baseLinea);
            det.setImpuesto(impLinea);
            det.setSubtotalFinal(subtotalLinea);

            venta.getDetalles().add(det);
            sumaLineas = sumaLineas.add(subtotalLinea);
        }

        BigDecimal descuentoTotal = req.descuentoTotal() != null ? req.descuentoTotal() : BigDecimal.ZERO;
        BigDecimal total = sumaLineas.subtract(descuentoTotal).setScale(2, RoundingMode.HALF_UP);

        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total de la venta debe ser mayor a cero");
        }

        BigDecimal subtotalSinImpuesto = factorIva.compareTo(BigDecimal.ONE) > 0
            ? total.divide(factorIva, 2, RoundingMode.HALF_UP)
            : total;
        BigDecimal impuestoTotal = total.subtract(subtotalSinImpuesto);

        BigDecimal totalRecibido = req.pagos().stream()
            .map(VentaPagoRequest::monto)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalRecibido.compareTo(total) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto pagado es menor al total de la venta");
        }

        BigDecimal vuelto = totalRecibido.subtract(total).setScale(2, RoundingMode.HALF_UP);
        boolean tieneEfectivo = req.pagos().stream().anyMatch(p -> "EFECTIVO".equals(p.metodo()));
        if (vuelto.compareTo(BigDecimal.ZERO) > 0 && !tieneEfectivo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se permite vuelto cuando existe un pago en EFECTIVO");
        }

        boolean vueltoAplicado = false;
        for (VentaPagoRequest pr : req.pagos()) {
            VentaPago pago = new VentaPago();
            pago.setVenta(venta);
            pago.setMetodo(pr.metodo());
            pago.setReferencia(pr.referencia());
            pago.setRecibido(pr.monto());

            if ("EFECTIVO".equals(pr.metodo()) && !vueltoAplicado && vuelto.compareTo(BigDecimal.ZERO) > 0) {
                pago.setMonto(pr.monto().subtract(vuelto));
                pago.setCambio(vuelto);
                vueltoAplicado = true;
            } else {
                pago.setMonto(pr.monto());
                pago.setCambio(BigDecimal.ZERO);
            }
            venta.getPagos().add(pago);
        }

        venta.setDescuentoTotal(descuentoTotal);
        venta.setSubtotalSinImpuesto(subtotalSinImpuesto);
        venta.setImpuestoTotal(impuestoTotal);
        venta.setTotal(total);

        Venta guardada = ventaRepo.save(venta);
        guardada.setNumeroTicket(String.format("POS-%06d", guardada.getId()));
        guardada = ventaRepo.save(guardada);

        Long sucursalId = guardada.getSucursal().getId();
        for (VentaDetalle det : guardada.getDetalles()) {
            inventarioService.registrarMovimiento(
                sucursalId,
                det.getProducto().getId(),
                "VENTA",
                det.getCantidadBase(),
                det.getProducto().getCostoPromedio(),
                "VENTA",
                guardada.getId(),
                "Venta " + guardada.getNumeroTicket(),
                username
            );
        }

        return mapearVenta(guardada);
    }

    @Transactional
    public VentaResponse anularVenta(Long id, String username) {
        Venta venta = ventaRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venta no encontrada"));

        if (!"COMPLETADA".equals(venta.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La venta ya se encuentra anulada");
        }

        venta.setEstado("ANULADA");
        ventaRepo.save(venta);

        Long sucursalId = venta.getSucursal().getId();
        for (VentaDetalle det : venta.getDetalles()) {
            inventarioService.registrarMovimiento(
                sucursalId,
                det.getProducto().getId(),
                "ANULACION_VENTA",
                det.getCantidadBase(),
                det.getProducto().getCostoPromedio(),
                "ANULACION_VENTA",
                venta.getId(),
                "Anulación de Venta " + venta.getNumeroTicket(),
                username
            );
        }

        return mapearVenta(venta);
    }

    private VentaResponse mapearVenta(Venta v) {
        List<VentaDetalleResponse> detalles = v.getDetalles().stream()
            .map(d -> new VentaDetalleResponse(
                d.getId(),
                d.getProducto().getId(),
                d.getProducto().getSku(),
                d.getProducto().getNombre(),
                d.getPresentacion().getId(),
                d.getPresentacion().getNombre(),
                d.getCantidadPresentacion(),
                d.getCantidadBase(),
                d.getPrecioUnitarioFinal(),
                d.getDescuento(),
                d.getSubtotalFinal()
            ))
            .toList();

        List<VentaPagoResponse> pagos = v.getPagos().stream()
            .map(p -> new VentaPagoResponse(p.getId(), p.getMetodo(), p.getMonto(), p.getReferencia()))
            .toList();

        BigDecimal vueltoTotal = v.getPagos().stream()
            .map(p -> p.getCambio() != null ? p.getCambio() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new VentaResponse(
            v.getId(),
            v.getNumeroTicket(),
            v.getSucursal().getId(),
            v.getTurnoCaja().getId(),
            v.getCliente().getId(),
            v.getCliente().getNit(),
            v.getCliente().getNombre(),
            v.getUsuario().getUsername(),
            v.getCreadoEn(),
            v.getSubtotalSinImpuesto(),
            v.getImpuestoTotal(),
            v.getDescuentoTotal(),
            v.getTotal(),
            vueltoTotal,
            v.getEstado(),
            detalles,
            pagos
        );
    }
}
