package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class HorarioNoDisponibleException extends NegocioException {
    public HorarioNoDisponibleException() {
        super(HttpStatus.CONFLICT, "HORARIO_NO_DISPONIBLE", "Ese horario ya no está disponible.");
    }
}
