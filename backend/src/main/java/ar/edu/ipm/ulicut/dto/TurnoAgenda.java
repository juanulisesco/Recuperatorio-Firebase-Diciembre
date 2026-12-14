package ar.edu.ipm.ulicut.dto;

import java.time.LocalDateTime;

/** Vista del peluquero: nombre y apellido del cliente, nunca su email. */
public record TurnoAgenda(Long id, LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin,
                          String clienteNombre, String clienteApellido, String servicio) {
}
