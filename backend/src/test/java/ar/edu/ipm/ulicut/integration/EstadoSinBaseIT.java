package ar.edu.ipm.ulicut.integration;

import ar.edu.ipm.ulicut.repository.EstadoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con la base inaccesible el backend no debe declararse "funcionando". */
class EstadoSinBaseIT extends BaseIntegracionTest {

    @MockitoBean
    private EstadoRepository estadoRepository;

    @Test
    void sinAccesoALaBaseLaPaginaYElChequeoInformanElProblema() throws Exception {
        when(estadoRepository.verificarConexion()).thenReturn(false);

        mvc.perform(get("/"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("hay un problema con la base de datos")))
                .andExpect(content().string(not(containsString("funcionando correctamente"))));
        mvc.perform(get("/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.estado").value("error"));
    }
}
