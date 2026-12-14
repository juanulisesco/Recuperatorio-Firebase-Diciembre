package ar.edu.ipm.ulicut.dto;

public record UsuarioRespuesta(Long id, String nombre, String apellido, String email,
                               boolean esPeluquero, boolean esAdmin) {
}
