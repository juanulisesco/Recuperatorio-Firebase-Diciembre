package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.CambioContraseniaSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/actual")
    @Operation(summary = "Perfil del usuario autenticado")
    public UsuarioRespuesta perfil(Authentication autenticacion) {
        return usuarioService.obtenerPerfil(SesionActual.idUsuario(autenticacion));
    }

    @PutMapping("/actual/contrasenia")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambio de la contraseña propia")
    public void cambiarContrasenia(Authentication autenticacion, @Valid @RequestBody CambioContraseniaSolicitud solicitud) {
        usuarioService.cambiarContrasenia(SesionActual.idUsuario(autenticacion), solicitud);
    }

    @GetMapping
    @Operation(summary = "Lista de clientes y peluqueros (ADMIN)")
    public List<UsuarioRespuesta> listar() {
        return usuarioService.listarUsuarios();
    }
}
