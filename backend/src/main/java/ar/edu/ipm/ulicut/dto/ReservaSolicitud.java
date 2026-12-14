package ar.edu.ipm.ulicut.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ReservaSolicitud(
        @NotNull Long peluqueroId,
        @NotNull @Schema(example = "2027-01-04T10:00:00") LocalDateTime fechaHoraInicio,
        @NotNull Long servicioId,
        @Schema(description = "Solo ADMIN: cliente en cuyo nombre se reserva. Prohibido para CLIENTE.")
        Long clienteId) {
}
