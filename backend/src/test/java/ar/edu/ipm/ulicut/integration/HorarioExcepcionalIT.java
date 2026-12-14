package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.entity.Usuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HorarioExcepcionalIT extends BaseIntegracionTest {

    private static final String RUTA = "/api/horarios-excepcionales";

    private static LocalDate domingo() {
        return lunesFuturo().plusDays(6);
    }

    private String cuerpo(Usuario peluquero, LocalDateTime inicio) throws Exception {
        return json(Map.of("peluqueroId", peluquero.getId(), "fechaHoraInicio", inicio.toString()));
    }

    private ResultActions crear(String tokenAdmin, Usuario peluquero, LocalDateTime inicio) throws Exception {
        return mvc.perform(con(post(RUTA), tokenAdmin).contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(peluquero, inicio)));
    }

    private long crearOk(String tokenAdmin, Usuario peluquero, LocalDateTime inicio) throws Exception {
        String respuesta = crear(tokenAdmin, peluquero, inicio).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return leer(respuesta).get("id").asLong();
    }

    private ResultActions horarios(String token, Usuario peluquero, LocalDate fecha) throws Exception {
        return mvc.perform(con(get("/api/peluqueros/" + peluquero.getId() + "/horarios-disponibles")
                .param("fecha", fecha.toString()), token));
    }

    private long reservar(String token, Usuario peluquero, LocalDateTime inicio) throws Exception {
        String respuesta = mvc.perform(con(post("/api/turnos"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(peluquero.getId(), inicio, 1L)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return leer(respuesta).get("id").asLong();
    }

    @Test
    void ciclo_completo_alta_reserva_bloqueo_cancelacion_y_baja() throws Exception {
        administrador("adm@correo.com");
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String admin = token("adm@correo.com");
        String cli = token("cli@correo.com");
        LocalDateTime inicio = domingo().atTime(20, 17);

        mvc.perform(con(post(RUTA), admin).contentType(MediaType.APPLICATION_JSON).content(cuerpo(p, inicio)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("LIBRE"))
                .andExpect(jsonPath("$.fechaHoraInicio").value(iso(inicio)))
                .andExpect(jsonPath("$.fechaHoraFin").value(iso(inicio.plusHours(1))))
                .andExpect(jsonPath("$.peluqueroId").value(p.getId()));
        long id = leer(mvc.perform(con(get(RUTA), admin)).andReturn().getResponse().getContentAsString())
                .get(0).get("id").asLong();

        horarios(cli, p, domingo())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].origen").value("EXCEPCIONAL"))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(inicio)));

        long turno = reservar(cli, p, inicio);
        horarios(cli, p, domingo()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(con(get(RUTA + "/" + id), admin))
                .andExpect(jsonPath("$.estado").value("RESERVADO"))
                .andExpect(jsonPath("$.turnoId").value(turno));

        mvc.perform(con(put(RUTA + "/" + id), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p, inicio.plusHours(2))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("HORARIO_RESERVADO"));
        mvc.perform(con(delete(RUTA + "/" + id), admin))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("HORARIO_RESERVADO"));

        mvc.perform(con(post("/api/turnos/" + turno + "/cancelacion"), cli)).andExpect(status().isOk());
        mvc.perform(con(get(RUTA + "/" + id), admin)).andExpect(jsonPath("$.estado").value("LIBRE"));
        horarios(cli, p, domingo()).andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(con(delete(RUTA + "/" + id), admin)).andExpect(status().isNoContent());
        horarios(cli, p, domingo()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(con(get(RUTA), admin)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(con(get(RUTA + "/" + id), admin)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM horarios_excepcionales WHERE NOT activo", Integer.class))
                .as("baja lógica: la fila se conserva").isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT estado FROM turnos WHERE id = ?", String.class, turno))
                .isEqualTo("CANCELADO");
    }

    @Test
    void rechazaHorariosQueSeSuperponenConLaJornadaConOtroExcepcionalOInvalidos() throws Exception {
        administrador("adm@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String admin = token("adm@correo.com");
        LocalDate lunes = lunesFuturo();

        crear(admin, p, lunes.atTime(10, 30)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_JORNADA_HABITUAL"));
        crear(admin, p, lunes.atTime(9, 30)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_JORNADA_HABITUAL"));
        crear(admin, p, lunes.atTime(12, 0)).andExpect(status().isCreated());
        crear(admin, p, lunes.atTime(19, 0)).andExpect(status().isCreated());
        crear(admin, p, lunes.atTime(12, 0)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_HORARIO_EXCEPCIONAL"));
        crear(admin, p, lunes.atTime(19, 45)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_HORARIO_EXCEPCIONAL"));

        crear(admin, p, LocalDateTime.now().minusDays(1).withSecond(0).withNano(0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FECHA_PASADA"));
        mvc.perform(con(post(RUTA), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("peluqueroId", p.getId(), "fechaHoraInicio", domingo().atTime(20, 0, 30).toString()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("VALIDACION"));
        mvc.perform(con(post(RUTA), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("peluqueroId", 9999, "fechaHoraInicio", domingo().atTime(20, 0).toString()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("PELUQUERO_INEXISTENTE"));
    }

    @Test
    void soloElAdministradorGestionaHorariosExcepcionales() throws Exception {
        cliente("cli@correo.com");
        Usuario p = peluquero("pel@correo.com");
        administrador("adm@correo.com");
        long id = crearOk(token("adm@correo.com"), p, domingo().atTime(20, 0));
        for (String email : new String[]{"cli@correo.com", "pel@correo.com"}) {
            String token = token(email);
            crear(token, p, domingo().atTime(22, 0)).andExpect(status().isForbidden());
            mvc.perform(con(get(RUTA), token)).andExpect(status().isForbidden());
            mvc.perform(con(get(RUTA + "/" + id), token)).andExpect(status().isForbidden());
            mvc.perform(con(put(RUTA + "/" + id), token).contentType(MediaType.APPLICATION_JSON)
                    .content(cuerpo(p, domingo().atTime(22, 0)))).andExpect(status().isForbidden());
            mvc.perform(con(delete(RUTA + "/" + id), token)).andExpect(status().isForbidden());
        }
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
    }

    @Test
    void listaConFiltrosPorPeluqueroDiaYEstado() throws Exception {
        administrador("adm@correo.com");
        cliente("cli@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String admin = token("adm@correo.com");
        LocalDate domingo = domingo();
        crearOk(admin, p1, domingo.atTime(20, 0));
        crearOk(admin, p1, domingo.atTime(21, 30));
        crearOk(admin, p2, domingo.atTime(20, 0));
        crearOk(admin, p2, domingo.plusDays(7).atTime(9, 0));
        reservar(token("cli@correo.com"), p1, domingo.atTime(20, 0));

        mvc.perform(con(get(RUTA), admin)).andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(domingo.atTime(20, 0))));
        mvc.perform(con(get(RUTA).param("peluqueroId", p1.getId().toString()), admin))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(con(get(RUTA).param("fecha", domingo.toString()), admin)).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(con(get(RUTA).param("estado", "RESERVADO"), admin)).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].peluqueroId").value(p1.getId()));
        mvc.perform(con(get(RUTA).param("estado", "LIBRE").param("peluqueroId", p1.getId().toString()), admin))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void sinHorariosElListadoEstaVacio() throws Exception {
        administrador("adm@correo.com");
        mvc.perform(con(get(RUTA), token("adm@correo.com"))).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void modificaUnHorarioLibreYLosClientesVenSoloElNuevo() throws Exception {
        administrador("adm@correo.com");
        cliente("cli@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String admin = token("adm@correo.com");
        String cli = token("cli@correo.com");
        long id = crearOk(admin, p1, domingo().atTime(20, 0));
        crearOk(admin, p1, domingo().atTime(23, 0));

        mvc.perform(con(put(RUTA + "/" + id), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p2, domingo().atTime(18, 45))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.peluqueroId").value(p2.getId()))
                .andExpect(jsonPath("$.fechaHoraInicio").value(iso(domingo().atTime(18, 45))));
        horarios(cli, p1, domingo()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(domingo().atTime(23, 0))));
        horarios(cli, p2, domingo()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fechaHoraInicio").value(iso(domingo().atTime(18, 45))));

        mvc.perform(con(put(RUTA + "/" + id), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p1, domingo().atTime(23, 30))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_HORARIO_EXCEPCIONAL"));
        mvc.perform(con(put(RUTA + "/" + id), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p2, lunesFuturo().atTime(10, 0))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("SOLAPAMIENTO_JORNADA_HABITUAL"));
        mvc.perform(con(put(RUTA + "/" + id), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p2, domingo().atTime(18, 45).plusMinutes(10))))
                .andExpect(status().isOk());
        mvc.perform(con(put(RUTA + "/99999"), admin).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(p2, domingo().atTime(18, 45)))).andExpect(status().isNotFound());
    }

    @Test
    void elAdministradorReservaEnNombreDeUnClienteSobreUnHorarioExcepcional() throws Exception {
        administrador("adm@correo.com");
        Usuario c = cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String admin = token("adm@correo.com");
        LocalDateTime inicio = domingo().atTime(20, 17);
        crearOk(admin, p, inicio);

        String cuerpoReserva = json(Map.of("peluqueroId", p.getId(), "fechaHoraInicio", inicio.toString(),
                "servicioId", 2L, "clienteId", c.getId()));
        mvc.perform(con(post("/api/turnos"), admin).contentType(MediaType.APPLICATION_JSON).content(cuerpoReserva))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precio").value(15000.0))
                .andExpect(jsonPath("$.cliente.id").value(c.getId()))
                .andExpect(jsonPath("$.fechaHoraFin").value(iso(inicio.plusHours(1))));
    }

    @Test
    void unClienteNoPuedeTenerDosTurnosQueSeSolapanAunqueSeanConPeluquerosDistintos() throws Exception {
        administrador("adm@correo.com");
        cliente("cli@correo.com");
        Usuario p1 = peluquero("p1@correo.com");
        Usuario p2 = peluquero("p2@correo.com");
        String admin = token("adm@correo.com");
        String cli = token("cli@correo.com");
        crearOk(admin, p1, domingo().atTime(20, 0));
        crearOk(admin, p2, domingo().atTime(20, 30));
        crearOk(admin, p2, domingo().atTime(22, 0));

        reservar(cli, p1, domingo().atTime(20, 0));
        mvc.perform(con(post("/api/turnos"), cli).contentType(MediaType.APPLICATION_JSON)
                        .content(reserva(p2.getId(), domingo().atTime(20, 30), 1L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_CON_TURNO_SIMULTANEO"));
        reservar(cli, p2, domingo().atTime(22, 0));
    }

    @Test
    void dosAltasSimultaneasDelMismoIntervaloConfirmanSoloUna() throws Exception {
        administrador("adm@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String admin = token("adm@correo.com");
        String cuerpo = cuerpo(p, domingo().atTime(20, 0));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            resultados.add(pool.submit(() -> {
                salida.await();
                return mvc.perform(con(post(RUTA), admin).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                        .andReturn().getResponse().getStatus();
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
        assertThat(jdbc.queryForObject("SELECT count(*) FROM horarios_excepcionales WHERE activo", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void reservaYBajaSimultaneasNuncaDejanUnTurnoSobreUnHorarioEliminado() throws Exception {
        administrador("adm@correo.com");
        cliente("cli@correo.com");
        Usuario p = peluquero("p1@correo.com");
        String admin = token("adm@correo.com");
        String cli = token("cli@correo.com");
        LocalDateTime inicio = domingo().atTime(20, 0);
        long id = crearOk(admin, p, inicio);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        Future<Integer> reserva = pool.submit(() -> {
            salida.await();
            return mvc.perform(con(post("/api/turnos"), cli).contentType(MediaType.APPLICATION_JSON)
                    .content(reserva(p.getId(), inicio, 1L))).andReturn().getResponse().getStatus();
        });
        Future<Integer> baja = pool.submit(() -> {
            salida.await();
            return mvc.perform(con(delete(RUTA + "/" + id), admin)).andReturn().getResponse().getStatus();
        });
        salida.countDown();
        int estadoReserva = reserva.get();
        int estadoBaja = baja.get();
        pool.shutdown();

        Integer reservados = jdbc.queryForObject("SELECT count(*) FROM turnos WHERE estado = 'RESERVADO'", Integer.class);
        Boolean activo = jdbc.queryForObject("SELECT activo FROM horarios_excepcionales WHERE id = ?", Boolean.class, id);
        if (estadoReserva == 201) {
            assertThat(estadoBaja).isEqualTo(409);
            assertThat(activo).isTrue();
            assertThat(reservados).isEqualTo(1);
        } else {
            assertThat(estadoBaja).isEqualTo(204);
            assertThat(activo).isFalse();
            assertThat(reservados).isZero();
        }
    }
}
