package ar.edu.ipm.ulicut.integration;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** El frontend vive en otro origen: solo el configurado en ulicut.cors-origenes puede llamar a la API. */
class CorsIT extends BaseIntegracionTest {

    private static final String ORIGEN_PERMITIDO = "http://localhost:5173";

    @Test
    void laSolicitudPreviaDelOrigenPermitidoEsAceptadaConAutorizacionYJson() throws Exception {
        mvc.perform(options("/api/sesiones")
                        .header(HttpHeaders.ORIGIN, ORIGEN_PERMITIDO)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_PERMITIDO))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, org.hamcrest.Matchers.containsString("POST")));
    }

    @Test
    void unOrigenNoConfiguradoEsRechazado() throws Exception {
        mvc.perform(options("/api/sesiones")
                        .header(HttpHeaders.ORIGIN, "http://sitio-ajeno.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void laRespuestaRealAlOrigenPermitidoIncluyeLaCabeceraCors() throws Exception {
        cliente("cli@correo.com");
        mvc.perform(post("/api/sesiones")
                        .header(HttpHeaders.ORIGIN, ORIGEN_PERMITIDO)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "cli@correo.com", "contrasenia", CLAVE))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_PERMITIDO));
    }
}
