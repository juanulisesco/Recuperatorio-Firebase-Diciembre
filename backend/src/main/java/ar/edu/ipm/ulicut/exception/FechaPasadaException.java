package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class FechaPasadaException extends NegocioException {
    public FechaPasadaException() {
        super(HttpStatus.BAD_REQUEST, "FECHA_PASADA", "El día y horario elegidos ya pasaron.");
    }
}
