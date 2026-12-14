package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class SolapamientoHorarioExcepcionalException extends NegocioException {
    public SolapamientoHorarioExcepcionalException() {
        super(HttpStatus.CONFLICT, "SOLAPAMIENTO_HORARIO_EXCEPCIONAL",
                "El peluquero ya tiene un horario excepcional que se superpone con ese horario.");
    }
}
