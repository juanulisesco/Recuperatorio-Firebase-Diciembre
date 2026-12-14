package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.config.AdministradorInicialInicializador;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AutenticacionIT extends BaseIntegracionTest {

    @Autowired
    private AdministradorInicialInicializador inicializador;

    private String registro(String email) throws Exception {
        return json(Map.of("nombre", "Ana", "apellido", "García", "email", email, "contrasenia", CLAVE));
    }

    @Test
    void registraUnClienteSinRolesEspeciales() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(registro("ana@correo.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esPeluquero").value(false))
                .andExpect(jsonPath("$.esAdmin").value(false))
                .andExpect(jsonPath("$.email").value("ana@correo.com"))
                .andExpect(jsonPath("$.contrasenia").doesNotExist());
    }

    @Test
    void elRegistroPublicoIgnoraCualquierIntentoDeFijarRoles() throws Exception {
        String cuerpo = json(Map.of("nombre", "Eva", "apellido", "X", "email", "eva@correo.com",
                "contrasenia", CLAVE, "esAdmin", true, "esPeluquero", true));
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esPeluquero").value(false))
                .andExpect(jsonPath("$.esAdmin").value(false));
    }

    @Test
    void rechazaEmailDuplicadoSinDistinguirMayusculas() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(registro("ana@correo.com")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(registro("ANA@Correo.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EMAIL_DUPLICADO"));
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        String cuerpo = json(Map.of("nombre", "", "apellido", "X", "email", "no-es-email", "contrasenia", "corta"));
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    void iniciaSesionYDevuelveElRolDeCadaTipoDeCuenta() throws Exception {
        cliente("cli@correo.com");
        peluquero("pel@correo.com");
        administrador("adm@correo.com");
        String cuerpoCliente = json(Map.of("email", "cli@correo.com", "contrasenia", CLAVE));

        mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON).content(cuerpoCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.esPeluquero").value(false))
                .andExpect(jsonPath("$.usuario.esAdmin").value(false));

        mvc.perform(con(get("/api/usuarios/actual"), token("pel@correo.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.esPeluquero").value(true));
        mvc.perform(con(get("/api/usuarios/actual"), token("adm@correo.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.esAdmin").value(true));
    }

    @Test
    void credencialesInvalidasDanElMismoMensajeSeaCualSeaElDatoIncorrecto() throws Exception {
        cliente("cli@correo.com");
        String contraseniaErronea = mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "cli@correo.com", "contrasenia", "OtraClave999"))))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String emailInexistente = mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "nadie@correo.com", "contrasenia", CLAVE))))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(contraseniaErronea).isEqualTo(emailInexistente).contains("CREDENCIALES_INVALIDAS");
    }

    @Test
    void sinTokenOConTokenInvalidoNoSeAccede() throws Exception {
        mvc.perform(get("/api/usuarios/actual")).andExpect(status().isUnauthorized());
        mvc.perform(con(get("/api/usuarios/actual"), "token.invalido.xyz")).andExpect(status().isUnauthorized());
    }

    @Test
    void cerrarSesionInvalidaElTokenAunqueNoHayaVencido() throws Exception {
        cliente("cli@correo.com");
        String token = token("cli@correo.com");
        mvc.perform(con(get("/api/usuarios/actual"), token)).andExpect(status().isOk());
        mvc.perform(con(delete("/api/sesiones/actual"), token)).andExpect(status().isNoContent());
        mvc.perform(con(get("/api/usuarios/actual"), token)).andExpect(status().isUnauthorized());
    }

    @Test
    void cambiaLaContraseniaPropia() throws Exception {
        cliente("cli@correo.com");
        String token = token("cli@correo.com");
        mvc.perform(con(put("/api/usuarios/actual/contrasenia"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("contraseniaActual", "incorrecta1", "contraseniaNueva", "NuevaClave123"))))
                .andExpect(status().isBadRequest());
        mvc.perform(con(put("/api/usuarios/actual/contrasenia"), token).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("contraseniaActual", CLAVE, "contraseniaNueva", "NuevaClave123"))))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "cli@correo.com", "contrasenia", CLAVE))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "cli@correo.com", "contrasenia", "NuevaClave123"))))
                .andExpect(status().isOk());
    }

    @Test
    void elAdministradorInicialSeCreaUnaSolaVezYNoSePisa() throws Exception {
        inicializador.run(null);
        Integer cantidad = jdbc.queryForObject("SELECT count(*) FROM usuarios WHERE es_admin", Integer.class);
        String hash = jdbc.queryForObject("SELECT contrasenia_hash FROM usuarios WHERE es_admin", String.class);
        assertThat(cantidad).isEqualTo(1);

        inicializador.run(null);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuarios WHERE es_admin", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT contrasenia_hash FROM usuarios WHERE es_admin", String.class))
                .isEqualTo(hash);

        mvc.perform(post("/api/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin.inicial@ulicut.test", "contrasenia", "AdminPrueba1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.esAdmin").value(true));
    }
}
