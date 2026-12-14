package ar.edu.ipm.ulicut.dto;

import ar.edu.ipm.ulicut.entity.EstadoHorario;
import java.time.LocalDateTime;

public record HorarioExcepcionalRespuesta(Long id, Long peluqueroId, String peluqueroNombre,
                                          LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin,
                                          EstadoHorario estado, Long turnoId) {
}
