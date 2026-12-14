package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

/** Error de negocio con código estable y estado HTTP; el manejador global lo traduce a JSON. */
public abstract class NegocioException extends RuntimeException {

    private final HttpStatus estado;
    private final String codigo;

    protected NegocioException(HttpStatus estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getCodigo() {
        return codigo;
    }
}
