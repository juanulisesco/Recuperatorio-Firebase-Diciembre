package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.dto.ServicioRespuesta;
import ar.edu.ipm.ulicut.service.ServicioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servicios")
@Tag(name = "Servicios")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @GetMapping
    @Operation(summary = "Catálogo de servicios y precios")
    public List<ServicioRespuesta> listar() {
        return servicioService.listar();
    }
}
