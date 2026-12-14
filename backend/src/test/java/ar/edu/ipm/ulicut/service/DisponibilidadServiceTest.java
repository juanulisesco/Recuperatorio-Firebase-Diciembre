package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.HorarioDisponibleRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    // Lunes 4/1/2027, 12:00 hora local del negocio.
    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 4, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(JornadaHabitual.ZONA).toInstant(), JornadaHabitual.ZONA);

    @Mock
    private TurnoRepository turnoRepository;
    @Mock
    private HorarioExcepcionalRepository horarioExcepcionalRepository;
    @Mock
    private PeluqueroService peluqueroService;

    private DisponibilidadService servicio;

    @BeforeEach
    void preparar() {
        servicio = new DisponibilidadService(new JornadaHabitual(), turnoRepository, horarioExcepcionalRepository,
                peluqueroService, RELOJ);
        lenient().when(peluqueroService.obtenerPeluqueroValido(1L)).thenReturn(org.mockito.Mockito.mock(Usuario.class));
        lenient().when(turnoRepository.buscarInicios(eq(1L), eq(EstadoTurno.RESERVADO), any(), any())).thenReturn(List.of());
        lenient().when(horarioExcepcionalRepository.buscarLibres(eq(1L), any(), any(), eq(EstadoTurno.RESERVADO)))
                .thenReturn(List.of());
    }

    private List<Integer> horas(LocalDate fecha) {
        return servicio.obtenerHorariosDisponibles(1L, fecha).stream()
                .map(h -> h.fechaHoraInicio().getHour()).toList();
    }

    @Test
    void undiaLaboralFuturoTieneLosSieteInicios() {
        assertThat(horas(LocalDate.of(2027, 1, 5))).containsExactly(10, 11, 14, 15, 16, 17, 18);
    }

    @Test
    void cadaHorarioDuraUnaHoraYEsHabitual() {
        HorarioDisponibleRespuesta primero = servicio.obtenerHorariosDisponibles(1L, LocalDate.of(2027, 1, 5)).get(0);
        assertThat(primero.fechaHoraFin()).isEqualTo(primero.fechaHoraInicio().plusHours(1));
        assertThat(primero.origen()).isEqualTo("HABITUAL");
    }

    @Test
    void losDomingosNoTienenHorarios() {
        assertThat(horas(LocalDate.of(2027, 1, 10))).isEmpty();
    }

    @Test
    void losDiasPasadosNoTienenHorarios() {
        assertThat(horas(LocalDate.of(2027, 1, 2))).isEmpty();
    }

    @Test
    void hoyDevuelveSoloLosHorariosPosterioresALaHoraActual() {
        assertThat(horas(LocalDate.of(2027, 1, 4))).containsExactly(14, 15, 16, 17, 18);
    }

    @Test
    void excluyeLosHorariosYaReservados() {
        when(turnoRepository.buscarInicios(eq(1L), eq(EstadoTurno.RESERVADO), any(), any()))
                .thenReturn(List.of(LocalDateTime.of(2027, 1, 5, 10, 0), LocalDateTime.of(2027, 1, 5, 15, 0)));
        assertThat(horas(LocalDate.of(2027, 1, 5))).containsExactly(11, 14, 16, 17, 18);
    }

    @Test
    void losDomingosSoloTienenLosHorariosExcepcionalesLibres() {
        LocalDate domingo = LocalDate.of(2027, 1, 10);
        HorarioExcepcional excepcional = new HorarioExcepcional(org.mockito.Mockito.mock(Usuario.class),
                domingo.atTime(20, 17));
        when(horarioExcepcionalRepository.buscarLibres(eq(1L), any(), any(), eq(EstadoTurno.RESERVADO)))
                .thenReturn(List.of(excepcional));

        List<HorarioDisponibleRespuesta> horarios = servicio.obtenerHorariosDisponibles(1L, domingo);

        assertThat(horarios).hasSize(1);
        assertThat(horarios.get(0).origen()).isEqualTo("EXCEPCIONAL");
        assertThat(horarios.get(0).fechaHoraInicio()).isEqualTo(domingo.atTime(20, 17));
        assertThat(horarios.get(0).fechaHoraFin()).isEqualTo(domingo.atTime(21, 17));
    }

    @Test
    void losExcepcionalesSeIntercalanOrdenadosConLosHabituales() {
        LocalDate martes = LocalDate.of(2027, 1, 5);
        HorarioExcepcional noche = new HorarioExcepcional(org.mockito.Mockito.mock(Usuario.class), martes.atTime(20, 0));
        HorarioExcepcional descanso = new HorarioExcepcional(org.mockito.Mockito.mock(Usuario.class), martes.atTime(12, 0));
        when(horarioExcepcionalRepository.buscarLibres(eq(1L), any(), any(), eq(EstadoTurno.RESERVADO)))
                .thenReturn(List.of(descanso, noche));

        assertThat(horas(martes)).containsExactly(10, 11, 12, 14, 15, 16, 17, 18, 20);
    }

    @Test
    void unExcepcionalYaPasadoNoSeOfrece() {
        LocalDate hoy = LocalDate.of(2027, 1, 4);
        HorarioExcepcional pasado = new HorarioExcepcional(org.mockito.Mockito.mock(Usuario.class), hoy.atTime(9, 0));
        when(horarioExcepcionalRepository.buscarLibres(eq(1L), any(), any(), eq(EstadoTurno.RESERVADO)))
                .thenReturn(List.of(pasado));

        assertThat(horas(hoy)).containsExactly(14, 15, 16, 17, 18);
    }

    @Test
    void unPeluqueroInexistenteDaNoEncontrado() {
        when(peluqueroService.obtenerPeluqueroValido(99L)).thenThrow(new RecursoNoEncontradoException("no existe"));
        assertThatThrownBy(() -> servicio.obtenerHorariosDisponibles(99L, LocalDate.of(2027, 1, 5)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
