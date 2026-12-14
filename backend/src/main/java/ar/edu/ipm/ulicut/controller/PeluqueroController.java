package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.HorarioDisponibleRespuesta;
import ar.edu.ipm.ulicut.dto.PersonaResumen;
import ar.edu.ipm.ulicut.dto.RegistroSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.service.DisponibilidadService;
import ar.edu.ipm.ulicut.service.PeluqueroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/peluqueros")
@Tag(name = "Peluqueros")
public class PeluqueroController {

    private final PeluqueroService peluqueroService;
    private final DisponibilidadService disponibilidadService;

    public PeluqueroController(PeluqueroService peluqueroService, DisponibilidadService disponibilidadService) {
        this.peluqueroService = peluqueroService;
        this.disponibilidadService = disponibilidadService;
    }

    @GetMapping
    @Operation(summary = "Lista de peluqueros (datos públicos)")
    public List<PersonaResumen> listar() {
        return peluqueroService.listarResumen();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Alta de un peluquero (ADMIN)")
    public UsuarioRespuesta crear(@Valid @RequestBody RegistroSolicitud solicitud) {
        return peluqueroService.crear(solicitud);
    }

    @GetMapping("/{peluqueroId}/horarios-disponibles")
    @Operation(summary = "Horarios libres de un peluquero para un día (vacío si es domingo o ya pasó)")
    public List<HorarioDisponibleRespuesta> horariosDisponibles(
            @PathVariable Long peluqueroId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return disponibilidadService.obtenerHorariosDisponibles(peluqueroId, fecha);
    }
}
