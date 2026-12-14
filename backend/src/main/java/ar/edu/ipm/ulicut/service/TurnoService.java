package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.ReservaSolicitud;
import ar.edu.ipm.ulicut.dto.TurnoAgenda;
import ar.edu.ipm.ulicut.dto.TurnoRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Servicio;
import ar.edu.ipm.ulicut.entity.Turno;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.AccesoDenegadoException;
import ar.edu.ipm.ulicut.exception.ClienteConTurnoSimultaneoException;
import ar.edu.ipm.ulicut.exception.FechaPasadaException;
import ar.edu.ipm.ulicut.exception.FueraDeJornadaException;
import ar.edu.ipm.ulicut.exception.HorarioNoDisponibleException;
import ar.edu.ipm.ulicut.exception.NegocioException;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.exception.TurnoNoCancelableException;
import ar.edu.ipm.ulicut.exception.TurnoYaCanceladoException;
import ar.edu.ipm.ulicut.exception.ValidacionException;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.ServicioRepository;
import ar.edu.ipm.ulicut.repository.TurnoEspecificaciones;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TurnoService {

    private static final LocalDateTime DESDE_SIEMPRE = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime HASTA_SIEMPRE = LocalDateTime.of(2999, 12, 31, 0, 0);
    private static final String INDICE_CLIENTE = "ex_turnos_cliente_sin_solapamiento";

    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final HorarioExcepcionalRepository horarioExcepcionalRepository;
    private final PeluqueroService peluqueroService;
    private final JornadaHabitual jornada;
    private final Mapeador mapeador;
    private final Clock reloj;

    public TurnoService(TurnoRepository turnoRepository, UsuarioRepository usuarioRepository,
                        ServicioRepository servicioRepository, HorarioExcepcionalRepository horarioExcepcionalRepository,
                        PeluqueroService peluqueroService, JornadaHabitual jornada, Mapeador mapeador, Clock reloj) {
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.horarioExcepcionalRepository = horarioExcepcionalRepository;
        this.peluqueroService = peluqueroService;
        this.jornada = jornada;
        this.mapeador = mapeador;
        this.reloj = reloj;
    }

    /** Un CLIENTE reserva para sí; un ADMIN lo hace en nombre de un cliente existente. */
    @Transactional
    public TurnoRespuesta reservar(ReservaSolicitud solicitud, Long usuarioId) {
        Usuario actor = cargarUsuario(usuarioId);
        Usuario cliente = resolverCliente(actor, solicitud.clienteId());
        Usuario peluquero = peluqueroService.obtenerPeluqueroValido(solicitud.peluqueroId());
        Servicio servicio = servicioRepository.findById(solicitud.servicioId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El servicio indicado no existe."));

        LocalDateTime inicio = solicitud.fechaHoraInicio();
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new FechaPasadaException();
        }
        // Un horario excepcional activo del peluquero tiene prioridad sobre la grilla habitual.
        Optional<HorarioExcepcional> excepcional = horarioExcepcionalRepository
                .buscarActivoPorPeluqueroEInicioConBloqueo(peluquero.getId(), inicio);
        if (excepcional.isPresent()) {
            if (turnoRepository.existsByHorarioExcepcionalIdAndEstado(excepcional.get().getId(), EstadoTurno.RESERVADO)) {
                throw new HorarioNoDisponibleException();
            }
        } else {
            if (!jornada.esInicioValido(inicio)) {
                throw new FueraDeJornadaException();
            }
            if (turnoRepository.existsByPeluqueroIdAndFechaHoraInicioAndEstado(peluquero.getId(), inicio, EstadoTurno.RESERVADO)) {
                throw new HorarioNoDisponibleException();
            }
        }
        if (turnoRepository.existeReservadoDelClienteEntre(cliente.getId(), EstadoTurno.RESERVADO,
                inicio.minus(JornadaHabitual.DURACION), inicio.plus(JornadaHabitual.DURACION))) {
            throw new ClienteConTurnoSimultaneoException();
        }

        Turno turno = new Turno(cliente, peluquero, servicio, inicio, servicio.getPrecio());
        excepcional.ifPresent(turno::asociarHorarioExcepcional);
        try {
            turnoRepository.saveAndFlush(turno);
        } catch (DataIntegrityViolationException e) {
            throw traducirConflicto(e);
        }
        return mapeador.turno(turno);
    }

    @Transactional(readOnly = true)
    public List<TurnoAgenda> obtenerAgenda(Long peluqueroId, LocalDate fecha) {
        LocalDateTime desde = fecha != null ? fecha.atStartOfDay() : DESDE_SIEMPRE;
        LocalDateTime hasta = fecha != null ? fecha.plusDays(1).atStartOfDay() : HASTA_SIEMPRE;
        return turnoRepository.buscarAgenda(peluqueroId, EstadoTurno.RESERVADO, desde, hasta).stream()
                .map(mapeador::agenda).toList();
    }

    @Transactional(readOnly = true)
    public List<TurnoRespuesta> listarMisTurnos(Long clienteId) {
        return turnoRepository.buscarHistorial(clienteId).stream().map(mapeador::turno).toList();
    }

    @Transactional(readOnly = true)
    public List<TurnoRespuesta> listarTodos(Long peluqueroId, Long clienteId, LocalDate fecha, EstadoTurno estado) {
        return turnoRepository.findAll(TurnoEspecificaciones.filtrar(peluqueroId, clienteId, fecha, estado),
                Sort.by("fechaHoraInicio")).stream().map(mapeador::turno).toList();
    }

    /** Cliente: solo sus turnos reservados y futuros. Administrador: cualquier turno reservado. */
    @Transactional
    public TurnoRespuesta cancelar(Long turnoId, Long usuarioId) {
        Usuario actor = cargarUsuario(usuarioId);
        Turno turno = turnoRepository.buscarConDetalle(turnoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El turno indicado no existe."));
        if (!actor.isEsAdmin()) {
            if (actor.isEsPeluquero() || !turno.getCliente().getId().equals(actor.getId())) {
                throw new TurnoNoCancelableException("No podés cancelar este turno.");
            }
        }
        if (turno.getEstado() == EstadoTurno.CANCELADO) {
            throw new TurnoYaCanceladoException();
        }
        if (!actor.isEsAdmin() && !turno.getFechaHoraInicio().isAfter(LocalDateTime.now(reloj))) {
            throw new TurnoNoCancelableException("No se puede cancelar un turno que ya se realizó.");
        }
        turno.cancelar();
        turnoRepository.saveAndFlush(turno);
        return mapeador.turno(turno);
    }

    private Usuario resolverCliente(Usuario actor, Long clienteId) {
        if (actor.isEsAdmin()) {
            if (clienteId == null) {
                throw new ValidacionException("El cliente es obligatorio para reservar en su nombre.");
            }
            Usuario cliente = usuarioRepository.findById(clienteId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("El cliente indicado no existe."));
            if (cliente.isEsPeluquero() || cliente.isEsAdmin()) {
                throw new ValidacionException("El usuario indicado no es un cliente.");
            }
            return cliente;
        }
        if (actor.isEsPeluquero()) {
            throw new AccesoDenegadoException("Los peluqueros no pueden reservar turnos.");
        }
        if (clienteId != null) {
            throw new ValidacionException("Un cliente solo puede reservar turnos para sí mismo.");
        }
        return actor;
    }

    private Usuario cargarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no existe."));
    }

    private NegocioException traducirConflicto(DataIntegrityViolationException e) {
        String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
        return detalle.contains(INDICE_CLIENTE)
                ? new ClienteConTurnoSimultaneoException()
                : new HorarioNoDisponibleException();
    }
}
