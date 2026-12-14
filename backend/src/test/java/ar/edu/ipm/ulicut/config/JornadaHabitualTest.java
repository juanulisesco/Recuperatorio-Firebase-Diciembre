package ar.edu.ipm.ulicut.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JornadaHabitualTest {

    private final JornadaHabitual jornada = new JornadaHabitual();
    private static final LocalDate LUNES = LocalDate.of(2027, 1, 4);
    private static final LocalDate DOMINGO = LocalDate.of(2027, 1, 10);

    private boolean solapa(LocalDateTime inicio) {
        return jornada.seSolapaConJornada(inicio, inicio.plusHours(1));
    }

    @Test
    void sinSolapamientoEnDomingoNiDeNoche() {
        assertThat(solapa(DOMINGO.atTime(10, 0))).isFalse();
        assertThat(solapa(DOMINGO.atTime(20, 17))).isFalse();
        assertThat(solapa(LUNES.atTime(20, 0))).isFalse();
        assertThat(solapa(LUNES.atTime(8, 0))).isFalse();
    }

    @Test
    void losBordesQueSoloSeTocanNoSeSolapan() {
        assertThat(solapa(LUNES.atTime(9, 0))).as("termina justo a las 10:00").isFalse();
        assertThat(solapa(LUNES.atTime(12, 0))).as("el descanso de 12 a 13").isFalse();
        assertThat(solapa(LUNES.atTime(13, 0))).as("el descanso termina justo a las 14:00").isFalse();
        assertThat(solapa(LUNES.atTime(19, 0))).as("empieza justo al cerrar").isFalse();
    }

    @Test
    void cualquierSuperposicionConLaJornadaSeDetecta() {
        assertThat(solapa(LUNES.atTime(9, 30))).isTrue();
        assertThat(solapa(LUNES.atTime(10, 0))).isTrue();
        assertThat(solapa(LUNES.atTime(11, 30))).isTrue();
        assertThat(solapa(LUNES.atTime(13, 30))).isTrue();
        assertThat(solapa(LUNES.atTime(18, 30))).isTrue();
    }

    @Test
    void elInicioValidoDeLaGrillaExigeHoraEnPuntoDeLaJornada() {
        assertThat(jornada.esInicioValido(LUNES.atTime(10, 0))).isTrue();
        assertThat(jornada.esInicioValido(LUNES.atTime(10, 30))).isFalse();
        assertThat(jornada.esInicioValido(LUNES.atTime(12, 0))).isFalse();
        assertThat(jornada.esInicioValido(DOMINGO.atTime(10, 0))).isFalse();
    }
}
