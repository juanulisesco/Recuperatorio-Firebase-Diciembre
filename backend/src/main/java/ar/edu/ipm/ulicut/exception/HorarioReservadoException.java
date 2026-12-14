package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class HorarioReservadoException extends NegocioException {
    public HorarioReservadoException() {
        super(HttpStatus.CONFLICT, "HORARIO_RESERVADO",
                "El horario tiene un turno reservado: primero cancelá ese turno.");
    }
}
