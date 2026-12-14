package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class SolapamientoJornadaHabitualException extends NegocioException {
    public SolapamientoJornadaHabitualException() {
        super(HttpStatus.CONFLICT, "SOLAPAMIENTO_JORNADA_HABITUAL",
                "Ese horario se superpone con la jornada habitual, que ya está disponible para reservar.");
    }
}
