package ar.edu.ipm.ulicut.controller;

import ar.edu.ipm.ulicut.service.EstadoService;
import ar.edu.ipm.ulicut.service.EstadoService.Estado;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/** Páginas públicas de verificación: no exponen credenciales ni parámetros internos. */
@RestController
@Hidden
public class EstadoController {

    private final EstadoService estadoService;

    public EstadoController(EstadoService estadoService) {
        this.estadoService = estadoService;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public ResponseEntity<String> pagina() {
        Estado estado = estadoService.obtener();
        String titulo = estado.operativo()
                ? "Ulicut backend: funcionando correctamente"
                : "Ulicut backend: hay un problema con la base de datos";
        String color = estado.operativo() ? "#1b7f3b" : "#b3261e";
        String html = """
                <!doctype html>
                <html lang="es">
                <head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Ulicut - Estado del backend</title>
                <style>body{font-family:system-ui,sans-serif;max-width:36rem;margin:4rem auto;padding:0 1rem}
                h1{color:%s;font-size:1.5rem}p{color:#5b6675}</style></head>
                <body><h1>%s</h1><p>Versión: %s</p></body>
                </html>
                """.formatted(color, titulo, HtmlUtils.htmlEscape(estado.version()));
        return ResponseEntity.status(estado.operativo() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(html);
    }

    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> salud() {
        Estado estado = estadoService.obtener();
        return ResponseEntity.status(estado.operativo() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("estado", estado.operativo() ? "ok" : "error", "version", estado.version()));
    }
}
