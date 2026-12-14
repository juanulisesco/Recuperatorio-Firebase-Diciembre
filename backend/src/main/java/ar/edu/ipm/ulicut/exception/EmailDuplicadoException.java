package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class EmailDuplicadoException extends NegocioException {
    public EmailDuplicadoException() {
        super(HttpStatus.CONFLICT, "EMAIL_DUPLICADO", "Ya existe una cuenta con ese email.");
    }
}
