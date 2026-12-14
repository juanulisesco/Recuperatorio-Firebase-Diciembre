package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalRespuesta;
import ar.edu.ipm.ulicut.dto.HorarioExcepcionalSolicitud;
import ar.edu.ipm.ulicut.entity.EstadoHorario;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.FechaPasadaException;
import ar.edu.ipm.ulicut.exception.HorarioReservadoException;
import ar.edu.ipm.ulicut.exception.PeluqueroInexistenteException;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.exception.SolapamientoHorarioExcepcionalException;
import ar.edu.ipm.ulicut.exception.SolapamientoJornadaHabitualException;
import ar.edu.ipm.ulicut.exception.ValidacionException;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HorarioExcepcionalServiceTest {

    // Lunes 4/1/2027, 12:00 hora local del negocio.
    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 4, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(JornadaHabitual.ZONA).toInstant(), JornadaHabitual.ZONA);
    private static final LocalDateTime DOMINGO_2017 = LocalDateTime.of(2027, 1, 10, 20, 17);

    @Mock
    private HorarioExcepcionalRepository horarioRepository;
    @Mock
    private TurnoRepository turnoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private HorarioExcepcionalService servicio;
    private Usuario peluquero;

    @BeforeEach
    void preparar() {
        servicio = new HorarioExcepcionalService(horarioRepository, turnoRepository, usuarioRepository,
                new JornadaHabitual(), new Mapeador(RELOJ), RELOJ);
        peluquero = new Usuario("Pedro", "Navaja", "p@x.com", "hash", true, false);
        ReflectionTestUtils.setField(peluquero, "id", 3L);
        lenient().when(usuarioRepository.findById(3L)).thenReturn(Optional.of(peluquero));
        lenient().when(horarioRepository.existeActivoSolapado(anyLong(), any(), any(), anyLong())).thenReturn(false);
    }

    private HorarioExcepcionalSolicitud solicitud(LocalDateTime inicio) {
        return new HorarioExcepcionalSolicitud(3L, inicio);
    }

    private HorarioExcepcional horarioExistente(long id, LocalDateTime inicio) {
        HorarioExcepcional horario = new HorarioExcepcional(peluquero, inicio);
        ReflectionTestUtils.setField(horario, "id", id);
        when(horarioRepository.buscarActivoConBloqueo(id)).thenReturn(Optional.of(horario));
        return horario;
    }

    @Test
    void creaUnHorarioDeUnaHoraConMinutosArbitrariosFueraDeLaJornada() {
        HorarioExcepcionalRespuesta respuesta = servicio.crear(solicitud(DOMINGO_2017));

        ArgumentCaptor<HorarioExcepcional> captor = ArgumentCaptor.forClass(HorarioExcepcional.class);
        verify(horarioRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().isActivo()).isTrue();
        assertThat(respuesta.fechaHoraFin()).isEqualTo(DOMINGO_2017.plusHours(1));
        assertThat(respuesta.estado()).isEqualTo(EstadoHorario.LIBRE);
        assertThat(respuesta.peluqueroNombre()).isEqualTo("Pedro Navaja");
    }

    @Test
    void aceptaElDescansoDelMediodiaPorqueEstaFueraDeLaJornada() {
        servicio.crear(solicitud(LocalDateTime.of(2027, 1, 5, 12, 0)));
        verify(horarioRepository).saveAndFlush(any());
    }

    @Test
    void rechazaCualquierSuperposicionConLaJornadaHabitual() {
        for (LocalDateTime inicio : new LocalDateTime[]{
                LocalDateTime.of(2027, 1, 5, 10, 0), LocalDateTime.of(2027, 1, 5, 10, 30),
                LocalDateTime.of(2027, 1, 5, 9, 30), LocalDateTime.of(2027, 1, 5, 13, 30),
                LocalDateTime.of(2027, 1, 5, 18, 30)}) {
            assertThatThrownBy(() -> servicio.crear(solicitud(inicio)))
                    .as(inicio.toString()).isInstanceOf(SolapamientoJornadaHabitualException.class);
        }
        verify(horarioRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaInicioPasadoOSegundosYPeluqueroInexistente() {
        assertThatThrownBy(() -> servicio.crear(solicitud(AHORA.minusDays(1))))
                .isInstanceOf(FechaPasadaException.class);
        assertThatThrownBy(() -> servicio.crear(solicitud(DOMINGO_2017.plusSeconds(30))))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> servicio.crear(new HorarioExcepcionalSolicitud(99L, DOMINGO_2017)))
                .isInstanceOf(PeluqueroInexistenteException.class);

        Usuario cliente = new Usuario("C", "C", "c@x.com", "hash", false, false);
        ReflectionTestUtils.setField(cliente, "id", 5L);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(cliente));
        assertThatThrownBy(() -> servicio.crear(new HorarioExcepcionalSolicitud(5L, DOMINGO_2017)))
                .as("un cliente no es peluquero").isInstanceOf(PeluqueroInexistenteException.class);
    }

    @Test
    void rechazaSolaparseConOtroHorarioExcepcionalDelMismoPeluquero() {
        when(horarioRepository.existeActivoSolapado(3L, DOMINGO_2017, DOMINGO_2017.plusHours(1), -1L)).thenReturn(true);
        assertThatThrownBy(() -> servicio.crear(solicitud(DOMINGO_2017)))
                .isInstanceOf(SolapamientoHorarioExcepcionalException.class);
    }

    @Test
    void siLaRestriccionDeLaBaseRechazaUnaCargaSimultaneaSeTraduceAlMismoError() {
        when(horarioRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("exclusion"));
        assertThatThrownBy(() -> servicio.crear(solicitud(DOMINGO_2017)))
                .isInstanceOf(SolapamientoHorarioExcepcionalException.class);
    }

    @Test
    void modificaUnHorarioLibreExcluyendoseASiMismoDeLosSolapamientos() {
        HorarioExcepcional horario = horarioExistente(7L, DOMINGO_2017);
        LocalDateTime nuevo = DOMINGO_2017.plusMinutes(15);

        HorarioExcepcionalRespuesta respuesta = servicio.modificar(7L, solicitud(nuevo));

        verify(horarioRepository).existeActivoSolapado(3L, nuevo, nuevo.plusHours(1), 7L);
        assertThat(horario.getFechaHoraInicio()).isEqualTo(nuevo);
        assertThat(respuesta.fechaHoraFin()).isEqualTo(nuevo.plusHours(1));
    }

    @Test
    void noModificaNiEliminaUnHorarioConTurnoReservado() {
        HorarioExcepcional horario = horarioExistente(7L, DOMINGO_2017);
        when(turnoRepository.existsByHorarioExcepcionalIdAndEstado(7L, EstadoTurno.RESERVADO)).thenReturn(true);

        assertThatThrownBy(() -> servicio.modificar(7L, solicitud(DOMINGO_2017.plusDays(1))))
                .isInstanceOf(HorarioReservadoException.class);
        assertThatThrownBy(() -> servicio.eliminar(7L)).isInstanceOf(HorarioReservadoException.class);
        assertThat(horario.isActivo()).isTrue();
        assertThat(horario.getFechaHoraInicio()).isEqualTo(DOMINGO_2017);
    }

    @Test
    void laBajaDeUnHorarioLibreEsLogica() {
        HorarioExcepcional horario = horarioExistente(7L, DOMINGO_2017);
        servicio.eliminar(7L);
        assertThat(horario.isActivo()).isFalse();
        verify(horarioRepository).saveAndFlush(horario);
    }

    @Test
    void unHorarioInexistenteODadoDeBajaDaNoEncontrado() {
        when(horarioRepository.buscarActivoConBloqueo(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.eliminar(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.modificar(9L, solicitud(DOMINGO_2017)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
