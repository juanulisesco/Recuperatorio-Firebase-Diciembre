package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class FueraDeJornadaException extends NegocioException {
    public FueraDeJornadaException() {
        super(HttpStatus.BAD_REQUEST, "FUERA_DE_JORNADA",
                "El horario está fuera de la jornada de atención (lunes a sábado, 10:00 a 12:00 y 14:00 a 19:00).");
    }
}
