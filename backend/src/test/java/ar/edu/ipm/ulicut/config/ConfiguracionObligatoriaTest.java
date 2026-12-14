package ar.edu.ipm.ulicut.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class ConfiguracionObligatoriaTest {

    private static final String SECRETO = "una-clave-aleatoria-de-mas-de-32-caracteres";

    @Configuration
    @EnableConfigurationProperties(PropiedadesUlicut.class)
    static class Configuracion {
    }

    private final ApplicationContextRunner ejecutor = new ApplicationContextRunner()
            .withUserConfiguration(Configuracion.class);

    @Test
    void arrancaConLaConfiguracionCompleta() {
        ejecutor.withPropertyValues("ulicut.jwt-secreto=" + SECRETO, "ulicut.admin-email=dueno@ulicut.com",
                        "ulicut.admin-contrasenia=ContraseniaFuerte1")
                .run(contexto -> {
                    assertThat(contexto).hasNotFailed();
                    PropiedadesUlicut propiedades = contexto.getBean(PropiedadesUlicut.class);
                    assertThat(propiedades.adminNombre()).isEqualTo("Administrador");
                    assertThat(propiedades.corsOrigenes()).containsExactly("http://localhost:5173");
                });
    }

    @Test
    void fallaNombrandoLaPropiedadFaltanteSinMostrarOtrosValores() {
        ejecutor.withPropertyValues("ulicut.admin-email=dueno@ulicut.com", "ulicut.admin-contrasenia=ContraseniaFuerte1")
                .run(contexto -> {
                    assertThat(contexto).hasFailed();
                    assertThat(contexto.getStartupFailure()).hasStackTraceContaining("jwtSecreto");
                    assertThat(contexto.getStartupFailure().toString()).doesNotContain("ContraseniaFuerte1");
                });
    }

    @Test
    void fallaSiFaltaElAdministradorInicial() {
        ejecutor.withPropertyValues("ulicut.jwt-secreto=" + SECRETO)
                .run(contexto -> {
                    assertThat(contexto).hasFailed();
                    assertThat(contexto.getStartupFailure()).hasStackTraceContaining("adminEmail");
                    assertThat(contexto.getStartupFailure()).hasStackTraceContaining("adminContrasenia");
                });
    }

    @Test
    void rechazaUnSecretoCortoYUnaContraseniaDeAdministradorCorta() {
        ejecutor.withPropertyValues("ulicut.jwt-secreto=corto", "ulicut.admin-email=dueno@ulicut.com",
                        "ulicut.admin-contrasenia=1234")
                .run(contexto -> {
                    assertThat(contexto).hasFailed();
                    assertThat(contexto.getStartupFailure()).hasStackTraceContaining("jwtSecreto");
                    assertThat(contexto.getStartupFailure()).hasStackTraceContaining("adminContrasenia");
                });
    }
}
