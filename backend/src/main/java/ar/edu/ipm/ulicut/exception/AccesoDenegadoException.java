package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class AccesoDenegadoException extends NegocioException {
    public AccesoDenegadoException(String mensaje) {
        super(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", mensaje);
    }
}
