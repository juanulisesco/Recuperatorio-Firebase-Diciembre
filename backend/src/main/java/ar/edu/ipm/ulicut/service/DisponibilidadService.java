package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.HorarioDisponibleRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisponibilidadService {

    private final JornadaHabitual jornada;
    private final TurnoRepository turnoRepository;
    private final HorarioExcepcionalRepository horarioExcepcionalRepository;
    private final PeluqueroService peluqueroService;
    private final Clock reloj;

    public DisponibilidadService(JornadaHabitual jornada, TurnoRepository turnoRepository,
                                 HorarioExcepcionalRepository horarioExcepcionalRepository,
                                 PeluqueroService peluqueroService, Clock reloj) {
        this.jornada = jornada;
        this.turnoRepository = turnoRepository;
        this.horarioExcepcionalRepository = horarioExcepcionalRepository;
        this.peluqueroService = peluqueroService;
        this.reloj = reloj;
    }

    /**
     * Horarios libres y futuros del peluquero para un día: los habituales (vacío los domingos) más los
     * excepcionales activos que carguó el administrador, ordenados por inicio.
     */
    @Transactional(readOnly = true)
    public List<HorarioDisponibleRespuesta> obtenerHorariosDisponibles(Long peluqueroId, LocalDate fecha) {
        peluqueroService.obtenerPeluqueroValido(peluqueroId);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<HorarioDisponibleRespuesta> horarios = new ArrayList<>(habituales(peluqueroId, fecha, ahora));
        horarioExcepcionalRepository.buscarLibres(peluqueroId, fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(),
                        EstadoTurno.RESERVADO).stream()
                .filter(h -> h.getFechaHoraInicio().isAfter(ahora))
                .map(h -> new HorarioDisponibleRespuesta(h.getFechaHoraInicio(), h.getFechaHoraFin(), "EXCEPCIONAL"))
                .forEach(horarios::add);
        horarios.sort(Comparator.comparing(HorarioDisponibleRespuesta::fechaHoraInicio));
        return horarios;
    }

    private List<HorarioDisponibleRespuesta> habituales(Long peluqueroId, LocalDate fecha, LocalDateTime ahora) {
        if (!jornada.esDiaLaboral(fecha)) {
            return List.of();
        }
        Set<LocalDateTime> ocupados = new HashSet<>(turnoRepository.buscarInicios(
                peluqueroId, EstadoTurno.RESERVADO, fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()));
        return jornada.iniciosDelDia().stream()
                .map(fecha::atTime)
                .filter(inicio -> inicio.isAfter(ahora))
                .filter(inicio -> !ocupados.contains(inicio))
                .map(inicio -> new HorarioDisponibleRespuesta(inicio, inicio.plus(JornadaHabitual.DURACION), "HABITUAL"))
                .toList();
    }
}
