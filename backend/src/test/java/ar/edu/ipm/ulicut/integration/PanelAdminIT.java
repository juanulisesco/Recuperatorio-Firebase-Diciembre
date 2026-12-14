package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.entity.Usuario;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PanelAdminIT extends BaseIntegracionTest {

    private String datosPeluquero(String email) throws Exception {
        return json(Map.of("nombre", "Pedro", "apellido", "Navaja", "email", email, "contrasenia", CLAVE));
    }

    @Test
    void elAdministradorDaDeAltaPeluquerosQueLuegoInicianSesion() throws Exception {
        administrador("adm@correo.com");
        String tokenAdmin = token("adm@correo.com");

        mvc.perform(con(post("/api/peluqueros"), tokenAdmin).contentType(MediaType.APPLICATION_JSON)
                        .content(datosPeluquero("pedro@correo.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esPeluquero").value(true))
                .andExpect(jsonPath("$.esAdmin").value(false));
        mvc.perform(con(post("/api/peluqueros"), tokenAdmin).contentType(MediaType.APPLICATION_JSON)
                        .content(datosPeluquero("PEDRO@correo.com")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("EMAIL_DUPLICADO"));

        mvc.perform(con(get("/api/usuarios/actual"), token("pedro@correo.com")))
                .andExpect(jsonPath("$.esPeluquero").value(true));
    }

    @Test
    void soloElAdministradorGestionaPeluquerosUsuariosYClientes() throws Exception {
        cliente("cli@correo.com");
        peluquero("pel@correo.com");
        for (String email : new String[]{"cli@correo.com", "pel@correo.com"}) {
            String token = token(email);
            mvc.perform(con(post("/api/peluqueros"), token).contentType(MediaType.APPLICATION_JSON)
                            .content(datosPeluquero("otro@correo.com")))
                    .andExpect(status().isForbidden());
            mvc.perform(con(get("/api/usuarios"), token)).andExpect(status().isForbidden());
            mvc.perform(con(get("/api/clientes"), token)).andExpect(status().isForbidden());
            mvc.perform(con(get("/api/turnos"), token)).andExpect(status().isForbidden());
        }
    }

    @Test
    void listaUsuariosClientesYTurnosConFiltros() throws Exception {
        administrador("adm@correo.com");
        Usuario c1 = cliente("cli1@correo.com");
        cliente("cli2@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String tokenAdmin = token("adm@correo.com");
        String tokenCliente = token("cli1@correo.com");
        for (Usuario p : new Usuario[]{p1, p2}) {
            int hora = p == p1 ? 10 : 11;
            mvc.perform(con(post("/api/turnos"), tokenCliente).contentType(MediaType.APPLICATION_JSON)
                    .content(reserva(p.getId(), inicio(lunesFuturo(), hora), 1L))).andExpect(status().isCreated());
        }

        mvc.perform(con(get("/api/usuarios"), tokenAdmin))
                .andExpect(jsonPath("$", hasSize(4)));
        mvc.perform(con(get("/api/clientes"), tokenAdmin))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(get("/api/turnos"), tokenAdmin)).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(get("/api/turnos").param("peluqueroId", p1.getId().toString()), tokenAdmin))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].peluquero.id").value(p1.getId()));
        mvc.perform(con(get("/api/turnos").param("clienteId", c1.getId().toString())
                        .param("fecha", lunesFuturo().toString()).param("estado", "RESERVADO"), tokenAdmin))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(get("/api/turnos").param("estado", "CANCELADO"), tokenAdmin))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void elAdministradorReservaEnNombreDeUnClienteConLasMismasReglas() throws Exception {
        administrador("adm@correo.com");
        Usuario c = cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String tokenAdmin = token("adm@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 10);

        mvc.perform(con(post("/api/turnos"), tokenAdmin).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio, 1L)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACION"));

        String cuerpo = json(Map.of("peluqueroId", p.getId(), "fechaHoraInicio", inicio.toString(),
                "servicioId", 2L, "clienteId", c.getId()));
        mvc.perform(con(post("/api/turnos"), tokenAdmin).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cliente.id").value(c.getId()))
                .andExpect(jsonPath("$.precio").value(15000.0));
        mvc.perform(con(post("/api/turnos"), tokenAdmin).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict());

        String nombreDeUnPeluquero = json(Map.of("peluqueroId", p.getId(),
                "fechaHoraInicio", inicio(lunesFuturo(), 11).toString(), "servicioId", 1L, "clienteId", p.getId()));
        mvc.perform(con(post("/api/turnos"), tokenAdmin).contentType(MediaType.APPLICATION_JSON)
                        .content(nombreDeUnPeluquero))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unClienteNoPuedeReservarEnNombreDeOtro() throws Exception {
        Usuario otro = cliente("otro@correo.com");
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String cuerpo = json(Map.of("peluqueroId", p.getId(), "fechaHoraInicio", inicio(lunesFuturo(), 10).toString(),
                "servicioId", 1L, "clienteId", otro.getId()));
        mvc.perform(con(post("/api/turnos"), token("cli@correo.com")).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elAdministradorCancelaCualquierTurnoIncluidoUnoPasado() throws Exception {
        administrador("adm@correo.com");
        Usuario c = cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String tokenAdmin = token("adm@correo.com");
        String respuesta = mvc.perform(con(post("/api/turnos"), token("cli@correo.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio(lunesFuturo(), 10), 1L)))
                .andReturn().getResponse().getContentAsString();
        long id = leer(respuesta).get("id").asLong();
        long pasado = jdbc.queryForObject("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    creado_en, actualizado_en)
                VALUES (?, ?, 1, ?, 20000, 'RESERVADO', now(), now()) RETURNING id
                """, Long.class, c.getId(), p.getId(), LocalDateTime.now().minusDays(3));

        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), tokenAdmin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));
        mvc.perform(con(post("/api/turnos/" + pasado + "/cancelacion"), tokenAdmin)).andExpect(status().isOk());
        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), tokenAdmin)).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM turnos WHERE estado = 'CANCELADO'", Integer.class))
                .isEqualTo(2);
    }
}
