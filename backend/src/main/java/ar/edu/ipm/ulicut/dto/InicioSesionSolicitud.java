package ar.edu.ipm.ulicut.dto;

import jakarta.validation.constraints.NotBlank;

public record InicioSesionSolicitud(@NotBlank String email, @NotBlank String contrasenia) {
}
