package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.InicioSesionSolicitud;
import ar.edu.ipm.ulicut.dto.SesionRespuesta;
import ar.edu.ipm.ulicut.service.SesionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sesiones")
@Tag(name = "Sesiones")
public class SesionController {

    private final SesionService sesionService;

    public SesionController(SesionService sesionService) {
        this.sesionService = sesionService;
    }

    @PostMapping
    @SecurityRequirements
    @Operation(summary = "Inicio de sesión (devuelve el token JWT)")
    public SesionRespuesta iniciar(@Valid @RequestBody InicioSesionSolicitud solicitud) {
        return sesionService.iniciarSesion(solicitud);
    }

    @DeleteMapping("/actual")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cierre de sesión (revoca el token actual)")
    public void cerrar(@AuthenticationPrincipal Jwt jwt) {
        sesionService.cerrarSesion(jwt.getId(), jwt.getExpiresAt());
    }
}
