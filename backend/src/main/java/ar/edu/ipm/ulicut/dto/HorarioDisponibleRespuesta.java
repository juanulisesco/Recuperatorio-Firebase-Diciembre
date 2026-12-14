package ar.edu.ipm.ulicut.dto;

import java.time.LocalDateTime;

/** `origen` vale HABITUAL; `003-abm-turnos-disponibles` agrega EXCEPCIONAL. */
public record HorarioDisponibleRespuesta(LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin, String origen) {
}
