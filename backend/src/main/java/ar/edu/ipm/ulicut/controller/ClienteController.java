package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.RegistroSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.service.ClienteService;
import ar.edu.ipm.ulicut.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
@Tag(name = "Clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final UsuarioService usuarioService;

    public ClienteController(ClienteService clienteService, UsuarioService usuarioService) {
        this.clienteService = clienteService;
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Registro público de un cliente")
    public UsuarioRespuesta registrar(@Valid @RequestBody RegistroSolicitud solicitud) {
        return clienteService.registrar(solicitud);
    }

    @GetMapping
    @Operation(summary = "Lista de clientes (ADMIN)")
    public List<UsuarioRespuesta> listar() {
        return usuarioService.listarClientes();
    }
}
