package ar.edu.ipm.ulicut.exception;

import org.springframework.http.HttpStatus;

public class ClienteConTurnoSimultaneoException extends NegocioException {
    public ClienteConTurnoSimultaneoException() {
        super(HttpStatus.CONFLICT, "CLIENTE_CON_TURNO_SIMULTANEO",
                "El cliente ya tiene un turno reservado en ese día y horario.");
    }
}
