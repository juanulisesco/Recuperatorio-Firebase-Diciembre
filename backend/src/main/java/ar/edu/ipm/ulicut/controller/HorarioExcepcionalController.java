package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.HorarioExcepcionalRespuesta;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalSolicitud;
import ar.edu.ipm.ulicut.entity.EstadoHorario;
import ar.edu.ipm.ulicut.service.HorarioExcepcionalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** ABM de horarios excepcionales: solo ADMIN (regla en SeguridadConfig). */
@RestController
@RequestMapping("/api/horarios-excepcionales")
@Tag(name = "Horarios excepcionales (ADMIN)")
public class HorarioExcepcionalController {

    private final HorarioExcepcionalService horarioService;

    public HorarioExcepcionalController(HorarioExcepcionalService horarioService) {
        this.horarioService = horarioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Alta de un horario excepcional de 1 hora fuera de la jornada habitual")
    public HorarioExcepcionalRespuesta crear(@Valid @RequestBody HorarioExcepcionalSolicitud solicitud) {
        return horarioService.crear(solicitud);
    }

    @GetMapping
    @Operation(summary = "Lista de horarios excepcionales activos con filtros opcionales")
    public List<HorarioExcepcionalRespuesta> listar(
            @RequestParam(required = false) Long peluqueroId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) EstadoHorario estado) {
        return horarioService.listar(peluqueroId, fecha, estado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un horario excepcional")
    public HorarioExcepcionalRespuesta obtener(@PathVariable Long id) {
        return horarioService.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifica un horario excepcional libre (uno reservado devuelve 409)")
    public HorarioExcepcionalRespuesta modificar(@PathVariable Long id,
                                                 @Valid @RequestBody HorarioExcepcionalSolicitud solicitud) {
        return horarioService.modificar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Baja de un horario excepcional libre (uno reservado devuelve 409)")
    public void eliminar(@PathVariable Long id) {
        horarioService.eliminar(id);
    }
}
