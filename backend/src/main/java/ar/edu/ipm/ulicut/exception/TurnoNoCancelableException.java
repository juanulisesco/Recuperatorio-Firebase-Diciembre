package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class TurnoNoCancelableException extends NegocioException {
    public TurnoNoCancelableException(String mensaje) {
        super(HttpStatus.FORBIDDEN, "TURNO_NO_CANCELABLE", mensaje);
    }
}
