package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.service.CreadorUsuario;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de integración contra un PostgreSQL real embebido (sin Docker) con las migraciones Flyway aplicadas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegracionTest {

    protected static final String CLAVE = "Clave12345";
    private static final EmbeddedPostgres POSTGRES = iniciarPostgres();

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected CreadorUsuario creadorUsuario;

    private static EmbeddedPostgres iniciarPostgres() {
        try {
            EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    postgres.close();
                } catch (IOException e) {
                    // al cerrar la JVM no hay nada más que hacer
                }
            }));
            return postgres;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo iniciar PostgreSQL embebido", e);
        }
    }

    @DynamicPropertySource
    static void baseDeDatos(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
    }

    @BeforeEach
    void limpiarBase() {
        jdbc.execute("TRUNCATE turnos, tokens_revocados, usuarios RESTART IDENTITY CASCADE");
    }

    protected Usuario cliente(String email) {
        return creadorUsuario.crear("Cliente", "Prueba", email, CLAVE, false, false);
    }

    protected Usuario peluquero(String email) {
        return creadorUsuario.crear("Peluquero", "Prueba", email, CLAVE, true, false);
    }

    protected Usuario administrador(String email) {
        return creadorUsuario.crear("Dueño", "Prueba", email, CLAVE, false, true);
    }

    protected String token(String email) throws Exception {
        String respuesta = mvc.perform(MockMvcRequestBuilders.post("/api/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "contrasenia", CLAVE))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("token").asText();
    }

    protected MockHttpServletRequestBuilder con(MockHttpServletRequestBuilder solicitud, String token) {
        return solicitud.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    protected String json(Object objeto) throws JsonProcessingException {
        return objectMapper.writeValueAsString(objeto);
    }

    protected JsonNode leer(String contenido) throws JsonProcessingException {
        return objectMapper.readTree(contenido);
    }

    /** Un lunes de la semana próxima o posterior, siempre futuro. */
    protected static LocalDate lunesFuturo() {
        return LocalDate.now().plusDays(7).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    }

    protected static LocalDateTime inicio(LocalDate fecha, int hora) {
        return fecha.atTime(hora, 0);
    }

    /** Formato con el que la API serializa las fechas (segundos incluidos). */
    protected static String iso(LocalDateTime fechaHora) {
        return fechaHora.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    protected String reserva(Long peluqueroId, LocalDateTime inicio, long servicioId) throws JsonProcessingException {
        return json(Map.of("peluqueroId", peluqueroId, "fechaHoraInicio", inicio.toString(), "servicioId", servicioId));
    }
}
