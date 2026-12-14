package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalRespuesta;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalSolicitud;
import ar.edu.ipm.ulicut.entity.EstadoHorario;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.FechaPasadaException;
import ar.edu.ipm.ulicut.exception.HorarioReservadoException;
import ar.edu.ipm.ulicut.exception.PeluqueroInexistenteException;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.exception.SolapamientoHorarioExcepcionalException;
import ar.edu.ipm.ulicut.exception.SolapamientoJornadaHabitualException;
import ar.edu.ipm.ulicut.exception.ValidacionException;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalEspecificaciones;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ABM del administrador de horarios excepcionales (fuera de la jornada habitual). */
@Service
public class HorarioExcepcionalService {

    private static final long SIN_EXCLUSION = -1L;

    private final HorarioExcepcionalRepository horarioRepository;
    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final JornadaHabitual jornada;
    private final Mapeador mapeador;
    private final Clock reloj;

    public HorarioExcepcionalService(HorarioExcepcionalRepository horarioRepository, TurnoRepository turnoRepository,
                                     UsuarioRepository usuarioRepository, JornadaHabitual jornada,
                                     Mapeador mapeador, Clock reloj) {
        this.horarioRepository = horarioRepository;
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.jornada = jornada;
        this.mapeador = mapeador;
        this.reloj = reloj;
    }

    @Transactional
    public HorarioExcepcionalRespuesta crear(HorarioExcepcionalSolicitud solicitud) {
        Usuario peluquero = obtenerPeluquero(solicitud.peluqueroId());
        LocalDateTime inicio = validarInicio(solicitud.fechaHoraInicio());
        validarSinSolapamientos(peluquero, inicio, SIN_EXCLUSION);
        HorarioExcepcional horario = new HorarioExcepcional(peluquero, inicio);
        try {
            horarioRepository.saveAndFlush(horario);
        } catch (DataIntegrityViolationException e) {
            throw new SolapamientoHorarioExcepcionalException();
        }
        return mapeador.horarioExcepcional(horario, null);
    }

    @Transactional(readOnly = true)
    public List<HorarioExcepcionalRespuesta> listar(Long peluqueroId, LocalDate fecha, EstadoHorario estado) {
        List<HorarioExcepcional> horarios = horarioRepository.findAll(
                HorarioExcepcionalEspecificaciones.filtrar(peluqueroId, fecha), Sort.by("fechaHoraInicio"));
        Map<Long, Long> turnosPorHorario = turnosReservados(horarios);
        return horarios.stream()
                .map(h -> mapeador.horarioExcepcional(h, turnosPorHorario.get(h.getId())))
                .filter(r -> estado == null || r.estado() == estado)
                .toList();
    }

    @Transactional(readOnly = true)
    public HorarioExcepcionalRespuesta obtener(Long id) {
        HorarioExcepcional horario = horarioRepository.buscarActivo(id).orElseThrow(this::noEncontrado);
        return mapeador.horarioExcepcional(horario,
                turnoRepository.buscarTurnoDeHorario(id, EstadoTurno.RESERVADO).orElse(null));
    }

    /** Solo se modifica un horario libre; uno con turno reservado exige cancelar primero ese turno. */
    @Transactional
    public HorarioExcepcionalRespuesta modificar(Long id, HorarioExcepcionalSolicitud solicitud) {
        HorarioExcepcional horario = horarioRepository.buscarActivoConBloqueo(id).orElseThrow(this::noEncontrado);
        exigirLibre(horario);
        Usuario peluquero = obtenerPeluquero(solicitud.peluqueroId());
        LocalDateTime inicio = validarInicio(solicitud.fechaHoraInicio());
        // Se valida antes de modificar la entidad: una consulta posterior vaciaría el cambio contra la restricción.
        validarSinSolapamientos(peluquero, inicio, horario.getId());
        horario.reprogramar(peluquero, inicio);
        try {
            horarioRepository.saveAndFlush(horario);
        } catch (DataIntegrityViolationException e) {
            throw new SolapamientoHorarioExcepcionalException();
        }
        return mapeador.horarioExcepcional(horario, null);
    }

    /** Baja lógica: se conserva la fila para el historial de turnos cancelados que la referencian. */
    @Transactional
    public void eliminar(Long id) {
        HorarioExcepcional horario = horarioRepository.buscarActivoConBloqueo(id).orElseThrow(this::noEncontrado);
        exigirLibre(horario);
        horario.darDeBaja();
        horarioRepository.saveAndFlush(horario);
    }

    private Usuario obtenerPeluquero(Long peluqueroId) {
        return usuarioRepository.findById(peluqueroId)
                .filter(Usuario::isEsPeluquero)
                .orElseThrow(PeluqueroInexistenteException::new);
    }

    private LocalDateTime validarInicio(LocalDateTime inicio) {
        if (inicio.getSecond() != 0 || inicio.getNano() != 0) {
            throw new ValidacionException("La hora de inicio debe indicarse con precisión de minutos.");
        }
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new FechaPasadaException();
        }
        return inicio;
    }

    private void validarSinSolapamientos(Usuario peluquero, LocalDateTime inicio, long excluirId) {
        LocalDateTime fin = inicio.plus(JornadaHabitual.DURACION);
        if (jornada.seSolapaConJornada(inicio, fin)) {
            throw new SolapamientoJornadaHabitualException();
        }
        if (horarioRepository.existeActivoSolapado(peluquero.getId(), inicio, fin, excluirId)) {
            throw new SolapamientoHorarioExcepcionalException();
        }
    }

    private void exigirLibre(HorarioExcepcional horario) {
        if (turnoRepository.existsByHorarioExcepcionalIdAndEstado(horario.getId(), EstadoTurno.RESERVADO)) {
            throw new HorarioReservadoException();
        }
    }

    private Map<Long, Long> turnosReservados(List<HorarioExcepcional> horarios) {
        Map<Long, Long> resultado = new HashMap<>();
        if (horarios.isEmpty()) {
            return resultado;
        }
        List<Long> ids = horarios.stream().map(HorarioExcepcional::getId).toList();
        for (Object[] fila : turnoRepository.buscarTurnosDeHorarios(ids, EstadoTurno.RESERVADO)) {
            resultado.put((Long) fila[0], (Long) fila[1]);
        }
        return resultado;
    }

    private RecursoNoEncontradoException noEncontrado() {
        return new RecursoNoEncontradoException("El horario excepcional indicado no existe.");
    }
}
