package ar.edu.ipm.ulicut.dto;

import ar.edu.ipm.ulicut.entity.EstadoTurno;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TurnoRespuesta(Long id, LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin,
                             PersonaResumen peluquero, PersonaResumen cliente, ServicioRespuesta servicio,
                             BigDecimal precio, EstadoTurno estado, boolean esPasado) {
}
