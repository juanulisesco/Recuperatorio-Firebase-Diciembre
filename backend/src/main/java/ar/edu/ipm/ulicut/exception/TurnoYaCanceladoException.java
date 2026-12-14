package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class TurnoYaCanceladoException extends NegocioException {
    public TurnoYaCanceladoException() {
        super(HttpStatus.CONFLICT, "TURNO_YA_CANCELADO", "El turno ya fue cancelado.");
    }
}
