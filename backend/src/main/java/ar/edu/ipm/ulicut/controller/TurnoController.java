package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.ReservaSolicitud;
import ar.edu.ipm.ulicut.dto.TurnoAgenda;
import ar.edu.ipm.ulicut.dto.TurnoRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.service.TurnoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/turnos")
@Tag(name = "Turnos")
public class TurnoController {

    private final TurnoService turnoService;

    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reserva un turno (CLIENTE para sí; ADMIN en nombre de un cliente con clienteId)")
    public TurnoRespuesta reservar(Authentication autenticacion, @Valid @RequestBody ReservaSolicitud solicitud) {
        return turnoService.reservar(solicitud, SesionActual.idUsuario(autenticacion));
    }

    @GetMapping
    @Operation(summary = "Todos los turnos con filtros opcionales (ADMIN)")
    public List<TurnoRespuesta> listar(
            @RequestParam(required = false) Long peluqueroId,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) EstadoTurno estado) {
        return turnoService.listarTodos(peluqueroId, clienteId, fecha, estado);
    }

    @GetMapping("/mios")
    @Operation(summary = "Historial propio con todos los estados, más recientes primero (CLIENTE)")
    public List<TurnoRespuesta> misTurnos(Authentication autenticacion) {
        return turnoService.listarMisTurnos(SesionActual.idUsuario(autenticacion));
    }

    @GetMapping("/agenda")
    @Operation(summary = "Turnos ocupados propios por día y hora (PELUQUERO)")
    public List<TurnoAgenda> agenda(
            Authentication autenticacion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return turnoService.obtenerAgenda(SesionActual.idUsuario(autenticacion), fecha);
    }

    @PostMapping("/{id}/cancelacion")
    @Operation(summary = "Cancela un turno reservado y libera el horario (CLIENTE propio y futuro; ADMIN cualquiera)")
    public TurnoRespuesta cancelar(Authentication autenticacion, @PathVariable Long id) {
        return turnoService.cancelar(id, SesionActual.idUsuario(autenticacion));
    }
}
