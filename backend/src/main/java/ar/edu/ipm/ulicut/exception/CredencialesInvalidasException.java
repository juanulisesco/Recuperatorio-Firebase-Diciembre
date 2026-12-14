package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class CredencialesInvalidasException extends NegocioException {
    public CredencialesInvalidasException() {
        super(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "Email o contraseña incorrectos.");
    }
}
