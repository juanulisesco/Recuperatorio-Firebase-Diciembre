package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class ValidacionException extends NegocioException {
    public ValidacionException(String mensaje) {
        super(HttpStatus.BAD_REQUEST, "VALIDACION", mensaje);
    }
}
