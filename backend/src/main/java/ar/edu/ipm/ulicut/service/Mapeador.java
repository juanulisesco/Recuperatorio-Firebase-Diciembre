package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalRespuesta;
import ar.edu.ipm.ulicut.dto.PersonaResumen;
import ar.edu.ipm.ulicut.dto.ServicioRespuesta;
import ar.edu.ipm.ulicut.dto.TurnoAgenda;
import ar.edu.ipm.ulicut.dto.TurnoRespuesta;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoHorario;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Servicio;
import ar.edu.ipm.ulicut.entity.Turno;
import ar.edu.ipm.ulicut.entity.Usuario;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Convierte entidades en DTO; debe usarse dentro de una transacción (relaciones perezosas). */
@Component
public class Mapeador {

    private final Clock reloj;

    public Mapeador(Clock reloj) {
        this.reloj = reloj;
    }

    public UsuarioRespuesta usuario(Usuario u) {
        return new UsuarioRespuesta(u.getId(), u.getNombre(), u.getApellido(), u.getEmail(),
                u.isEsPeluquero(), u.isEsAdmin());
    }

    public PersonaResumen persona(Usuario u) {
        return new PersonaResumen(u.getId(), u.getNombre(), u.getApellido());
    }

    public ServicioRespuesta servicio(Servicio s) {
        return new ServicioRespuesta(s.getId(), s.getNombre(), s.getPrecio());
    }

    public TurnoRespuesta turno(Turno t) {
        LocalDateTime inicio = t.getFechaHoraInicio();
        return new TurnoRespuesta(t.getId(), inicio, inicio.plus(JornadaHabitual.DURACION),
                persona(t.getPeluquero()), persona(t.getCliente()), servicio(t.getServicio()),
                t.getPrecio(), t.getEstado(), inicio.isBefore(LocalDateTime.now(reloj)));
    }

    public HorarioExcepcionalRespuesta horarioExcepcional(HorarioExcepcional h, Long turnoReservadoId) {
        Usuario p = h.getPeluquero();
        return new HorarioExcepcionalRespuesta(h.getId(), p.getId(), p.getNombre() + " " + p.getApellido(),
                h.getFechaHoraInicio(), h.getFechaHoraFin(),
                turnoReservadoId == null ? EstadoHorario.LIBRE : EstadoHorario.RESERVADO, turnoReservadoId);
    }

    public TurnoAgenda agenda(Turno t) {
        LocalDateTime inicio = t.getFechaHoraInicio();
        return new TurnoAgenda(t.getId(), inicio, inicio.plus(JornadaHabitual.DURACION),
                t.getCliente().getNombre(), t.getCliente().getApellido(), t.getServicio().getNombre());
    }
}
