package ar.edu.ipm.ulicut.integration;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Matriz de permisos: todo endpoint protegido responde 401 sin sesión y 403 al rol que no corresponde. */
class SeguridadPorRolIT extends BaseIntegracionTest {

    private record Endpoint(String descripcion, MockHttpServletRequestBuilder solicitud, List<String> rolesPermitidos) {
    }

    private List<Endpoint> endpointsProtegidos() {
        String cuerpoVacio = "{}";
        return List.of(
                new Endpoint("GET /api/clientes", get("/api/clientes"), List.of("ADMIN")),
                new Endpoint("GET /api/usuarios", get("/api/usuarios"), List.of("ADMIN")),
                new Endpoint("POST /api/peluqueros", post("/api/peluqueros").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoVacio), List.of("ADMIN")),
                new Endpoint("GET /api/turnos", get("/api/turnos"), List.of("ADMIN")),
                new Endpoint("GET /api/turnos/mios", get("/api/turnos/mios"), List.of("CLIENTE")),
                new Endpoint("GET /api/turnos/agenda", get("/api/turnos/agenda"), List.of("PELUQUERO")),
                new Endpoint("POST /api/turnos", post("/api/turnos").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoVacio), List.of("CLIENTE", "ADMIN")),
                new Endpoint("POST /api/turnos/{id}/cancelacion", post("/api/turnos/1/cancelacion"),
                        List.of("CLIENTE", "ADMIN")),
                new Endpoint("GET horarios-disponibles", get("/api/peluqueros/1/horarios-disponibles")
                        .param("fecha", "2030-01-07"), List.of("CLIENTE", "ADMIN")),
                new Endpoint("POST /api/horarios-excepcionales", post("/api/horarios-excepcionales")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoVacio), List.of("ADMIN")),
                new Endpoint("GET /api/horarios-excepcionales", get("/api/horarios-excepcionales"), List.of("ADMIN")),
                new Endpoint("GET /api/horarios-excepcionales/{id}", get("/api/horarios-excepcionales/1"),
                        List.of("ADMIN")),
                new Endpoint("PUT /api/horarios-excepcionales/{id}", put("/api/horarios-excepcionales/1")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoVacio), List.of("ADMIN")),
                new Endpoint("DELETE /api/horarios-excepcionales/{id}", delete("/api/horarios-excepcionales/1"),
                        List.of("ADMIN")));
    }

    @Test
    void sinSesionTodoLoProtegidoDevuelve401() throws Exception {
        for (Endpoint e : endpointsProtegidos()) {
            int estado = mvc.perform(e.solicitud()).andReturn().getResponse().getStatus();
            assertThat(estado).as(e.descripcion()).isEqualTo(401);
        }
    }

    @Test
    void cadaRolSoloAccedeAlosEndpointsQueLeCorresponden() throws Exception {
        cliente("cli@correo.com");
        peluquero("pel@correo.com");
        administrador("adm@correo.com");
        List<String> roles = List.of("CLIENTE", "PELUQUERO", "ADMIN");
        List<String> emails = List.of("cli@correo.com", "pel@correo.com", "adm@correo.com");

        for (int i = 0; i < roles.size(); i++) {
            String token = token(emails.get(i));
            for (Endpoint e : endpointsProtegidos()) {
                if (!e.rolesPermitidos().contains(roles.get(i))) {
                    int estado = mvc.perform(con(e.solicitud(), token)).andReturn().getResponse().getStatus();
                    assertThat(estado).as("%s con rol %s", e.descripcion(), roles.get(i)).isEqualTo(403);
                }
            }
        }
    }

    @Test
    void noExistenEndpointsParaModificarTurnos() throws Exception {
        cliente("cli@correo.com");
        String token = token("cli@correo.com");
        for (MockHttpServletRequestBuilder solicitud : List.of(put("/api/turnos/1"), delete("/api/turnos/1"))) {
            int estado = mvc.perform(con(solicitud, token)).andReturn().getResponse().getStatus();
            assertThat(estado).isIn(404, 405);
        }
    }

    @Test
    void swaggerYLosDocumentosDeApiNoSePublicanFueraDeDesarrollo() throws Exception {
        assertThat(mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus()).isIn(401, 404);
        assertThat(mvc.perform(get("/swagger-ui/index.html")).andReturn().getResponse().getStatus()).isIn(401, 404);
    }
}
