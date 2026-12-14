package ar.edu.ipm.ulicut.integration;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EstadoIT extends BaseIntegracionTest {

    @Test
    void laPaginaDeEstadoEsPublicaEIndicaQueFuncionaCorrectamente() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(containsString("Ulicut backend: funcionando correctamente")))
                .andExpect(content().string(not(containsString("jdbc"))))
                .andExpect(content().string(not(containsString(CLAVE))));
    }

    @Test
    void elChequeoDeSaludEsPublicoYDevuelveEstadoYVersion() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.version").value("desconocida"));
    }

    @Test
    void elRestoDeLaApiSigueProtegido() throws Exception {
        mvc.perform(get("/api/servicios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }
}
