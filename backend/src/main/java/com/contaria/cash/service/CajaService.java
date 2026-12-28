package com.contaria.cash.service;

import com.contaria.cash.dto.CajaDtos.*;
import com.contaria.cash.entity.Caja;
import com.contaria.cash.entity.MovimientoCaja;
import com.contaria.cash.entity.TurnoCaja;
import com.contaria.cash.repository.CajaRepository;
import com.contaria.cash.repository.MovimientoCajaRepository;
import com.contaria.cash.repository.TurnoCajaRepository;
import com.contaria.config.entity.Sucursal;
import com.contaria.config.repository.SucursalRepository;
import com.contaria.security.entity.Usuario;
import com.contaria.security.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class CajaService {

    private final CajaRepository cajaRepo;
    private final TurnoCajaRepository turnoRepo;
    private final MovimientoCajaRepository movRepo;
    private final SucursalRepository sucursalRepo;
    private final UsuarioRepository usuarioRepo;

    public CajaService(
        CajaRepository cajaRepo,
        TurnoCajaRepository turnoRepo,
        MovimientoCajaRepository movRepo,
        SucursalRepository sucursalRepo,
        UsuarioRepository usuarioRepo
    ) {
        this.cajaRepo = cajaRepo;
        this.turnoRepo = turnoRepo;
        this.movRepo = movRepo;
        this.sucursalRepo = sucursalRepo;
        this.usuarioRepo = usuarioRepo;
    }

    @Transactional(readOnly = true)
    public List<CajaResponse> listarCajas(Long sucursalId) {
        return cajaRepo.findBySucursalIdAndActivoTrueOrderByNombreAsc(sucursalId).stream()
            .map(c -> new CajaResponse(c.getId(), c.getSucursal().getId(), c.getNombre()))
            .toList();
    }

    @Transactional
    public CajaResponse crearCaja(CajaRequest req) {
        Sucursal sucursal = sucursalRepo.findById(req.sucursalId())
            .filter(Sucursal::isActivo)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no encontrada o inactiva"));

        Caja caja = new Caja();
        caja.setSucursal(sucursal);
        caja.setNombre(req.nombre().trim());
        Caja guardada = cajaRepo.save(caja);
        return new CajaResponse(guardada.getId(), guardada.getSucursal().getId(), guardada.getNombre());
    }

    @Transactional(readOnly = true)
    public TurnoResponse obtenerTurnoActivo(Long cajaId) {
        TurnoCaja turno = turnoRepo.findByCajaIdAndEstado(cajaId, "ABIERTA")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay turno abierto en esta caja"));
        return mapearTurno(turno);
    }

    @Transactional
    public TurnoResponse abrirTurno(AbrirTurnoRequest req, String username) {
        Caja caja = cajaRepo.findByIdAndActivoTrue(req.cajaId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Caja no encontrada o inactiva"));

        if (turnoRepo.findByCajaIdAndEstado(caja.getId(), "ABIERTA").isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La caja ya tiene un turno abierto");
        }

        Usuario usuario = usuarioRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        TurnoCaja turno = new TurnoCaja();
        turno.setCaja(caja);
        turno.setUsuario(usuario);
        turno.setMontoApertura(req.montoApertura());
        turno.setEstado("ABIERTA");

        return mapearTurno(turnoRepo.save(turno));
    }

    @Transactional
    public MovimientoCajaResponse registrarMovimiento(Long turnoId, MovimientoCajaRequest req, String username) {
        TurnoCaja turno = turnoRepo.findById(turnoId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado"));

        if (!"ABIERTA".equals(turno.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno ya está cerrado");
        }

        Usuario usuario = usuarioRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        MovimientoCaja mov = new MovimientoCaja();
        mov.setTurnoCaja(turno);
        mov.setTipo(req.tipo());
        mov.setMonto(req.monto());
        mov.setConcepto(req.concepto().trim());
        mov.setUsuario(usuario);

        MovimientoCaja guardado = movRepo.save(mov);
        return new MovimientoCajaResponse(
            guardado.getId(),
            turno.getId(),
            guardado.getTipo(),
            guardado.getMonto(),
            guardado.getConcepto(),
            usuario.getUsername(),
            guardado.getCreadoEn()
        );
    }

    @Transactional
    public TurnoResponse cerrarTurno(Long turnoId, CerrarTurnoRequest req) {
        TurnoCaja turno = turnoRepo.findById(turnoId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado"));

        if (!"ABIERTA".equals(turno.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno ya se encuentra cerrado");
        }

        BigDecimal ventasEfectivo = turnoRepo.sumEfectivoNetoVentasCompletadas(turnoId);
        BigDecimal ingresos = movRepo.sumByTurnoAndTipo(turnoId, "INGRESO");
        BigDecimal egresos = movRepo.sumByTurnoAndTipo(turnoId, "EGRESO");

        BigDecimal esperado = turno.getMontoApertura()
            .add(ventasEfectivo)
            .add(ingresos)
            .subtract(egresos);

        BigDecimal diferencia = req.montoCierreDeclarado().subtract(esperado);

        turno.setFechaCierre(OffsetDateTime.now());
        turno.setMontoCierreEsperado(esperado);
        turno.setMontoCierreDeclarado(req.montoCierreDeclarado());
        turno.setDiferencia(diferencia);
        turno.setObservaciones(req.observaciones());
        turno.setEstado("CERRADA");

        return mapearTurno(turnoRepo.save(turno));
    }

    private TurnoResponse mapearTurno(TurnoCaja t) {
        return new TurnoResponse(
            t.getId(),
            t.getCaja().getId(),
            t.getCaja().getNombre(),
            t.getCaja().getSucursal().getId(),
            t.getUsuario().getUsername(),
            t.getFechaApertura(),
            t.getFechaCierre(),
            t.getMontoApertura(),
            t.getMontoCierreEsperado(),
            t.getMontoCierreDeclarado(),
            t.getDiferencia(),
            t.getEstado(),
            t.getObservaciones()
        );
    }
}
