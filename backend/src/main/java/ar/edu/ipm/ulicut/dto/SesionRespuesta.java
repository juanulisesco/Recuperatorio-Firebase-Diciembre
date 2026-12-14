package ar.edu.ipm.ulicut.dto;

import java.time.LocalDateTime;

public record SesionRespuesta(String token, LocalDateTime expiraEn, UsuarioRespuesta usuario) {
}
