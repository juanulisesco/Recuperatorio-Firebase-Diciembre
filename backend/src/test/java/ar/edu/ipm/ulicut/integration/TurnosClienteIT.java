package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.entity.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TurnosClienteIT extends BaseIntegracionTest {

    private long reservarTurno(String token, Usuario peluquero, LocalDateTime inicio) throws Exception {
        String respuesta = mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(peluquero.getId(), inicio, 1L)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return leer(respuesta).get("id").asLong();
    }

    /** Inserta un turno ya pasado directamente en la base (la API no permite reservarlo). */
    private long turnoPasado(Usuario cliente, Usuario peluquero, String estado) {
        return jdbc.queryForObject("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    creado_en, actualizado_en)
                VALUES (?, ?, 1, ?, 20000, ?, now(), now()) RETURNING id
                """, Long.class, cliente.getId(), peluquero.getId(), LocalDateTime.now().minusDays(5), estado);
    }

    @Test
    void elHistorialMuestraTodosLosEstadosYSoloLosTurnosPropios() throws Exception {
        Usuario c1 = cliente("cli1@correo.com");
        Usuario c2 = cliente("cli2@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token1 = token("cli1@correo.com");
        String token2 = token("cli2@correo.com");

        reservarTurno(token1, p, inicio(lunesFuturo(), 10));
        long cancelado = reservarTurno(token1, p, inicio(lunesFuturo(), 11));
        mvc.perform(con(post("/api/turnos/" + cancelado + "/cancelacion"), token1)).andExpect(status().isOk());
        turnoPasado(c1, p, "RESERVADO");
        reservarTurno(token2, p, inicio(lunesFuturo(), 14));

        String respuesta = mvc.perform(con(get("/api/turnos/mios"), token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andReturn().getResponse().getContentAsString();
        JsonNode lista = leer(respuesta);
        assertThat(lista.findValuesAsText("estado")).containsExactlyInAnyOrder("RESERVADO", "RESERVADO", "CANCELADO");
        assertThat(lista.get(2).get("esPasado").asBoolean()).as("el más antiguo va último y es pasado").isTrue();
        assertThat(lista.get(0).get("fechaHoraInicio").asText()).isGreaterThan(lista.get(1).get("fechaHoraInicio").asText());
        assertThat(c2.getId()).isNotNull();
    }

    @Test
    void unClienteSinTurnosVeUnaListaVacia() throws Exception {
        cliente("cli@correo.com");
        mvc.perform(con(get("/api/turnos/mios"), token("cli@correo.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void cancelarLiberaElHorarioParaOtroCliente() throws Exception {
        cliente("cli1@correo.com");
        cliente("cli2@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token1 = token("cli1@correo.com");
        String token2 = token("cli2@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 10);
        long id = reservarTurno(token1, p, inicio);

        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), token1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));
        mvc.perform(con(get("/api/peluqueros/" + p.getId() + "/horarios-disponibles")
                        .param("fecha", lunesFuturo().toString()), token2))
                .andExpect(jsonPath("$", hasSize(7)));
        mvc.perform(con(post("/api/turnos"), token2).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio, 1L)))
                .andExpect(status().isCreated());
    }

    @Test
    void rechazaCancelarTurnosAjenosPasadosOYaCancelados() throws Exception {
        Usuario c1 = cliente("cli1@correo.com");
        cliente("cli2@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token1 = token("cli1@correo.com");
        String token2 = token("cli2@correo.com");
        long id = reservarTurno(token1, p, inicio(lunesFuturo(), 10));
        long pasado = turnoPasado(c1, p, "RESERVADO");

        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), token2))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("TURNO_NO_CANCELABLE"));
        mvc.perform(con(post("/api/turnos/" + pasado + "/cancelacion"), token1))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("TURNO_NO_CANCELABLE"));
        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), token1)).andExpect(status().isOk());
        mvc.perform(con(post("/api/turnos/" + id + "/cancelacion"), token1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("TURNO_YA_CANCELADO"));
        mvc.perform(con(post("/api/turnos/99999/cancelacion"), token1)).andExpect(status().isNotFound());
    }

    @Test
    void losTurnosNoSePuedenModificar() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token = token("cli@correo.com");
        long id = reservarTurno(token, p, inicio(lunesFuturo(), 10));
        String cuerpo = json(Map.of("peluqueroId", p.getId()));
        mvc.perform(con(put("/api/turnos/" + id), token).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is4xxClientError());
        mvc.perform(con(patch("/api/turnos/" + id), token).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is4xxClientError());
        mvc.perform(con(delete("/api/turnos/" + id), token)).andExpect(status().is4xxClientError());
    }

    @Test
    void laAgendaDelPeluqueroMuestraSoloSusTurnosReservadosSinEmailDelCliente() throws Exception {
        cliente("cli@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String tokenCliente = token("cli@correo.com");
        LocalDate lunes = lunesFuturo();
        reservarTurno(tokenCliente, p1, inicio(lunes, 15));
        reservarTurno(tokenCliente, p1, inicio(lunes, 10));
        long cancelado = reservarTurno(tokenCliente, p1, inicio(lunes, 11));
        reservarTurno(tokenCliente, p2, inicio(lunes, 14));
        mvc.perform(con(post("/api/turnos/" + cancelado + "/cancelacion"), tokenCliente)).andExpect(status().isOk());

        mvc.perform(con(get("/api/turnos/agenda"), token("p1@correo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(inicio(lunes, 10))))
                .andExpect(jsonPath("$[1].fechaHoraInicio").value(iso(inicio(lunes, 15))))
                .andExpect(jsonPath("$[0].clienteNombre").value("Cliente"))
                .andExpect(jsonPath("$[0].servicio").value("Corte de pelo"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].clienteEmail").doesNotExist());
        mvc.perform(con(get("/api/turnos/agenda").param("fecha", lunes.plusDays(1).toString()), token("p1@correo.com")))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void soloElPeluqueroAccedeASuAgenda() throws Exception {
        cliente("cli@correo.com");
        administrador("adm@correo.com");
        mvc.perform(con(get("/api/turnos/agenda"), token("cli@correo.com"))).andExpect(status().isForbidden());
        mvc.perform(con(get("/api/turnos/agenda"), token("adm@correo.com"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/turnos/agenda")).andExpect(status().isUnauthorized());
    }
}
