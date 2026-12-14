package ar.edu.ipm.ulicut.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record HorarioExcepcionalSolicitud(
        @NotNull Long peluqueroId,
        @NotNull @Schema(description = "Hora local con segundos en 0; dura 1 hora", example = "2027-01-10T20:17:00")
        LocalDateTime fechaHoraInicio) {
}
