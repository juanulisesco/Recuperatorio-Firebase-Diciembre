package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.entity.Usuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReservaTurnoIT extends BaseIntegracionTest {

    private static final long CORTE = 1L;
    private static final long BARBA = 2L;
    private static final long CORTE_Y_BARBA = 3L;

    private int reservar(String token, Long peluqueroId, LocalDateTime inicio, long servicioId) throws Exception {
        return mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(peluqueroId, inicio, servicioId)))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void listaElCatalogoDeServiciosConSusPrecios() throws Exception {
        cliente("cli@correo.com");
        mvc.perform(con(get("/api/servicios"), token("cli@correo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nombre").value("Corte de pelo"))
                .andExpect(jsonPath("$[0].precio").value(20000.0))
                .andExpect(jsonPath("$[1].precio").value(15000.0))
                .andExpect(jsonPath("$[2].precio").value(25000.0));
    }

    @Test
    void listaLosPeluquerosSinDatosSensibles() throws Exception {
        cliente("cli@correo.com");
        peluquero("p1@correo.com");
        peluquero("p2@correo.com");
        mvc.perform(con(get("/api/peluqueros"), token("cli@correo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void muestraLosSieteHorariosHabitualesDeUnDiaLaboral() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        mvc.perform(con(get("/api/peluqueros/" + p.getId() + "/horarios-disponibles")
                        .param("fecha", lunesFuturo().toString()), token("cli@correo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(inicio(lunesFuturo(), 10))))
                .andExpect(jsonPath("$[0].fechaHoraFin").value(iso(inicio(lunesFuturo(), 11))))
                .andExpect(jsonPath("$[0].origen").value("HABITUAL"))
                .andExpect(jsonPath("$[6].fechaHoraInicio").value(iso(inicio(lunesFuturo(), 18))));
    }

    @Test
    void losDomingosYLosDiasPasadosNoTienenHorarios() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token = token("cli@correo.com");
        LocalDate domingo = lunesFuturo().plusDays(6);
        mvc.perform(con(get("/api/peluqueros/" + p.getId() + "/horarios-disponibles")
                        .param("fecha", domingo.toString()), token))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(con(get("/api/peluqueros/" + p.getId() + "/horarios-disponibles")
                        .param("fecha", LocalDate.now().minusDays(3).toString()), token))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void reservaUnTurnoConElPrecioDelServicioYLoQuitaDeLaDisponibilidad() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token = token("cli@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 10);

        mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio, CORTE_Y_BARBA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precio").value(25000.0))
                .andExpect(jsonPath("$.estado").value("RESERVADO"))
                .andExpect(jsonPath("$.esPasado").value(false))
                .andExpect(jsonPath("$.peluquero.id").value(p.getId()))
                .andExpect(jsonPath("$.servicio.nombre").value("Corte y Barba"));

        mvc.perform(con(get("/api/peluqueros/" + p.getId() + "/horarios-disponibles")
                        .param("fecha", lunesFuturo().toString()), token))
                .andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void rechazaHorariosFueraDeLaJornadaYFechasPasadas() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token = token("cli@correo.com");
        LocalDate lunes = lunesFuturo();

        for (int hora : new int[]{9, 12, 13, 19, 20}) {
            assertThat(reservar(token, p.getId(), inicio(lunes, hora), CORTE)).as("hora %d", hora).isEqualTo(400);
        }
        assertThat(reservar(token, p.getId(), lunes.atTime(10, 30), CORTE)).isEqualTo(400);
        assertThat(reservar(token, p.getId(), inicio(lunes.plusDays(6), 10), CORTE)).as("domingo").isEqualTo(400);

        mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), LocalDateTime.now().minusDays(2), CORTE)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("FECHA_PASADA"));
        mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio(lunes.plusDays(6), 10), CORTE)))
                .andExpect(jsonPath("$.codigo").value("FUERA_DE_JORNADA"));
    }

    @Test
    void rechazaUnHorarioYaOcupadoYDosTurnosSimultaneosDelMismoCliente() throws Exception {
        cliente("cli1@correo.com");
        cliente("cli2@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String token1 = token("cli1@correo.com");
        String token2 = token("cli2@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 10);

        assertThat(reservar(token1, p1.getId(), inicio, CORTE)).isEqualTo(201);

        mvc.perform(con(post("/api/turnos"), token2).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p1.getId(), inicio, CORTE)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("HORARIO_NO_DISPONIBLE"));

        mvc.perform(con(post("/api/turnos"), token1).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p2.getId(), inicio, BARBA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_CON_TURNO_SIMULTANEO"));

        assertThat(reservar(token2, p2.getId(), inicio, BARBA)).as("otro peluquero y otro cliente").isEqualTo(201);
    }

    @Test
    void validaPermisosYDatosDeLaReserva() throws Exception {
        Usuario c = cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String tokenCliente = token("cli@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 10);

        mvc.perform(post("/api/turnos").contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p.getId(), inicio, CORTE)))
                .andExpect(status().isUnauthorized());
        assertThat(reservar(token("p1@correo.com"), p.getId(), inicio, CORTE)).as("un peluquero no reserva").isEqualTo(403);
        assertThat(reservar(tokenCliente, 9999L, inicio, CORTE)).as("peluquero inexistente").isEqualTo(404);
        assertThat(reservar(tokenCliente, c.getId(), inicio, CORTE)).as("un cliente no es peluquero").isEqualTo(404);
        assertThat(reservar(tokenCliente, p.getId(), inicio, 9999L)).as("servicio inexistente").isEqualTo(404);
    }

    @Test
    void dosReservasSimultaneasDelMismoHorarioConfirmanSoloUna() throws Exception {
        cliente("cli1@correo.com");
        cliente("cli2@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String token1 = token("cli1@correo.com");
        String token2 = token("cli2@correo.com");
        LocalDateTime inicio = inicio(lunesFuturo(), 15);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (String token : List.of(token1, token2)) {
            resultados.add(pool.submit(() -> {
                salida.await();
                return reservar(token, p.getId(), inicio, CORTE);
            }));
        }
        salida.countDown();
        List<Integer> estados = new ArrayList<>();
        for (Future<Integer> futuro : resultados) {
            estados.add(futuro.get());
        }
        pool.shutdown();
        Collections.sort(estados);

        assertThat(estados).containsExactly(201, 409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM turnos WHERE estado = 'RESERVADO'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void unTercerPeluqueroFuncionaSinCambiosDeDiseno() throws Exception {
        cliente("cli@correo.com");
        peluquero("p1@correo.com");
        peluquero("p2@correo.com");
        Usuario tercero = peluquero("p3@correo.com");
        mvc.perform(con(get("/api/peluqueros"), token("cli@correo.com")))
                .andExpect(jsonPath("$", hasSize(3)));
        assertThat(reservar(token("cli@correo.com"), tercero.getId(), inicio(lunesFuturo(), 10), CORTE)).isEqualTo(201);
    }
}
