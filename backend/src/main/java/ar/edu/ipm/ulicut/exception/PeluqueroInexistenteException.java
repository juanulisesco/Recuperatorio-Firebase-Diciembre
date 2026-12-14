package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class PeluqueroInexistenteException extends NegocioException {
    public PeluqueroInexistenteException() {
        super(HttpStatus.BAD_REQUEST, "PELUQUERO_INEXISTENTE", "El peluquero indicado no existe.");
    }
}
