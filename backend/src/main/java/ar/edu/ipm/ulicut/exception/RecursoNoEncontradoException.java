package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class RecursoNoEncontradoException extends NegocioException {
    public RecursoNoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje);
    }
}
