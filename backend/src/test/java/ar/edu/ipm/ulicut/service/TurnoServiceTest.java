package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.dto.ReservaSolicitud;
import ar.edu.ipm.ulicut.dto.TurnoRespuesta;
import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import ar.edu.ipm.ulicut.entity.Servicio;
import ar.edu.ipm.ulicut.entity.Turno;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.AccesoDenegadoException;
import ar.edu.ipm.ulicut.exception.ClienteConTurnoSimultaneoException;
import ar.edu.ipm.ulicut.exception.FechaPasadaException;
import ar.edu.ipm.ulicut.exception.FueraDeJornadaException;
import ar.edu.ipm.ulicut.exception.HorarioNoDisponibleException;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.exception.TurnoNoCancelableException;
import ar.edu.ipm.ulicut.exception.TurnoYaCanceladoException;
import ar.edu.ipm.ulicut.exception.ValidacionException;
import ar.edu.ipm.ulicut.repository.HorarioExcepcionalRepository;
import ar.edu.ipm.ulicut.repository.ServicioRepository;
import ar.edu.ipm.ulicut.repository.TurnoRepository;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TurnoServiceTest {

    // Lunes 4/1/2027, 12:00 hora local del negocio.
    private static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 4, 12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(JornadaHabitual.ZONA).toInstant(), JornadaHabitual.ZONA);
    private static final LocalDateTime MARTES_10 = LocalDateTime.of(2027, 1, 5, 10, 0);

    @Mock
    private TurnoRepository turnoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ServicioRepository servicioRepository;
    @Mock
    private HorarioExcepcionalRepository horarioExcepcionalRepository;
    @Mock
    private PeluqueroService peluqueroService;

    private TurnoService servicio;
    private Usuario cliente;
    private Usuario otroCliente;
    private Usuario peluquero;
    private Usuario admin;
    private Servicio corte;

    private static Usuario usuario(long id, boolean peluquero, boolean admin) {
        Usuario u = new Usuario("N" + id, "A" + id, "u" + id + "@x.com", "hash", peluquero, admin);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void preparar() {
        servicio = new TurnoService(turnoRepository, usuarioRepository, servicioRepository,
                horarioExcepcionalRepository, peluqueroService, new JornadaHabitual(), new Mapeador(RELOJ), RELOJ);
        cliente = usuario(1, false, false);
        otroCliente = usuario(2, false, false);
        peluquero = usuario(3, true, false);
        admin = usuario(4, false, true);
        corte = BeanUtils.instantiateClass(Servicio.class);
        ReflectionTestUtils.setField(corte, "id", 1L);
        ReflectionTestUtils.setField(corte, "nombre", "Corte de pelo");
        ReflectionTestUtils.setField(corte, "precio", new BigDecimal("20000.00"));
        for (Usuario u : new Usuario[]{cliente, otroCliente, peluquero, admin}) {
            lenient().when(usuarioRepository.findById(u.getId())).thenReturn(Optional.of(u));
        }
        lenient().when(peluqueroService.obtenerPeluqueroValido(3L)).thenReturn(peluquero);
        lenient().when(servicioRepository.findById(1L)).thenReturn(Optional.of(corte));
        lenient().when(horarioExcepcionalRepository.buscarActivoPorPeluqueroEInicioConBloqueo(any(), any()))
                .thenReturn(Optional.empty());
    }

    private ReservaSolicitud solicitud(LocalDateTime inicio, Long clienteId) {
        return new ReservaSolicitud(3L, inicio, 1L, clienteId);
    }

    private Turno turnoDe(Usuario duenio, LocalDateTime inicio, EstadoTurno estado) {
        Turno turno = new Turno(duenio, peluquero, corte, inicio, corte.getPrecio());
        ReflectionTestUtils.setField(turno, "id", 10L);
        ReflectionTestUtils.setField(turno, "estado", estado);
        when(turnoRepository.buscarConDetalle(10L)).thenReturn(Optional.of(turno));
        return turno;
    }

    @Test
    void reservaCopiandoElPrecioDelServicio() {
        TurnoRespuesta respuesta = servicio.reservar(solicitud(MARTES_10, null), 1L);

        ArgumentCaptor<Turno> captor = ArgumentCaptor.forClass(Turno.class);
        verify(turnoRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getPrecio()).isEqualByComparingTo("20000");
        assertThat(captor.getValue().getEstado()).isEqualTo(EstadoTurno.RESERVADO);
        assertThat(respuesta.fechaHoraFin()).isEqualTo(MARTES_10.plusHours(1));
        assertThat(respuesta.esPasado()).isFalse();
    }

    @Test
    void rechazaUnInicioPasadoOIgualAlMomentoActual() {
        assertThatThrownBy(() -> servicio.reservar(solicitud(AHORA.minusHours(2), null), 1L))
                .isInstanceOf(FechaPasadaException.class);
        assertThatThrownBy(() -> servicio.reservar(solicitud(AHORA, null), 1L))
                .isInstanceOf(FechaPasadaException.class);
    }

    @Test
    void rechazaInicioFueraDeLaJornada() {
        for (LocalDateTime inicio : new LocalDateTime[]{
                LocalDateTime.of(2027, 1, 5, 9, 0), LocalDateTime.of(2027, 1, 5, 12, 0),
                LocalDateTime.of(2027, 1, 5, 13, 0), LocalDateTime.of(2027, 1, 5, 19, 0),
                LocalDateTime.of(2027, 1, 5, 10, 30), LocalDateTime.of(2027, 1, 10, 10, 0)}) {
            assertThatThrownBy(() -> servicio.reservar(solicitud(inicio, null), 1L))
                    .as(inicio.toString()).isInstanceOf(FueraDeJornadaException.class);
        }
        verify(turnoRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaHorarioOcupadoYClienteConTurnoSimultaneo() {
        when(turnoRepository.existsByPeluqueroIdAndFechaHoraInicioAndEstado(3L, MARTES_10, EstadoTurno.RESERVADO))
                .thenReturn(true);
        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, null), 1L))
                .isInstanceOf(HorarioNoDisponibleException.class);

        when(turnoRepository.existsByPeluqueroIdAndFechaHoraInicioAndEstado(3L, MARTES_10, EstadoTurno.RESERVADO))
                .thenReturn(false);
        when(turnoRepository.existeReservadoDelClienteEntre(1L, EstadoTurno.RESERVADO,
                MARTES_10.minusHours(1), MARTES_10.plusHours(1))).thenReturn(true);
        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, null), 1L))
                .isInstanceOf(ClienteConTurnoSimultaneoException.class);
    }

    @Test
    void rechazaServicioInexistenteYReservasDePeluqueros() {
        when(servicioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.reservar(new ReservaSolicitud(3L, MARTES_10, 9L, null), 1L))
                .isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, null), 3L))
                .isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void elAdministradorReservaEnNombreDeUnClienteExistente() {
        servicio.reservar(solicitud(MARTES_10, 2L), 4L);
        ArgumentCaptor<Turno> captor = ArgumentCaptor.forClass(Turno.class);
        verify(turnoRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getCliente()).isSameAs(otroCliente);

        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, null), 4L))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, 3L), 4L))
                .as("el destinatario debe ser un cliente").isInstanceOf(ValidacionException.class);
    }

    @Test
    void reservaUnHorarioExcepcionalActivoFueraDeLaJornadaYLoAsociaAlTurno() {
        LocalDateTime domingo = LocalDateTime.of(2027, 1, 10, 20, 17);
        HorarioExcepcional horario = new HorarioExcepcional(peluquero, domingo);
        ReflectionTestUtils.setField(horario, "id", 50L);
        when(horarioExcepcionalRepository.buscarActivoPorPeluqueroEInicioConBloqueo(3L, domingo))
                .thenReturn(Optional.of(horario));

        servicio.reservar(solicitud(domingo, null), 1L);

        ArgumentCaptor<Turno> captor = ArgumentCaptor.forClass(Turno.class);
        verify(turnoRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getFechaHoraInicio()).isEqualTo(domingo);
        assertThat(captor.getValue().getPrecio()).isEqualByComparingTo("20000");
    }

    @Test
    void rechazaUnHorarioExcepcionalQueYaTieneTurnoReservado() {
        LocalDateTime domingo = LocalDateTime.of(2027, 1, 10, 20, 17);
        HorarioExcepcional horario = new HorarioExcepcional(peluquero, domingo);
        ReflectionTestUtils.setField(horario, "id", 50L);
        when(horarioExcepcionalRepository.buscarActivoPorPeluqueroEInicioConBloqueo(3L, domingo))
                .thenReturn(Optional.of(horario));
        when(turnoRepository.existsByHorarioExcepcionalIdAndEstado(50L, EstadoTurno.RESERVADO)).thenReturn(true);

        assertThatThrownBy(() -> servicio.reservar(solicitud(domingo, null), 1L))
                .isInstanceOf(HorarioNoDisponibleException.class);
    }

    @Test
    void sinHorarioExcepcionalUnInicioFueraDeLaGrillaSigueSiendoRechazado() {
        assertThatThrownBy(() -> servicio.reservar(solicitud(LocalDateTime.of(2027, 1, 10, 20, 17), null), 1L))
                .isInstanceOf(FueraDeJornadaException.class);
    }

    @Test
    void unClienteNoPuedeIndicarOtroCliente() {
        assertThatThrownBy(() -> servicio.reservar(solicitud(MARTES_10, 2L), 1L))
                .isInstanceOf(ValidacionException.class);
    }

    @Test
    void elClienteCancelaSuTurnoFuturo() {
        Turno turno = turnoDe(cliente, MARTES_10, EstadoTurno.RESERVADO);
        TurnoRespuesta respuesta = servicio.cancelar(10L, 1L);
        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.CANCELADO);
        assertThat(respuesta.estado()).isEqualTo(EstadoTurno.CANCELADO);
    }

    @Test
    void elClienteNoCancelaTurnosAjenosPasadosNiYaCancelados() {
        turnoDe(otroCliente, MARTES_10, EstadoTurno.RESERVADO);
        assertThatThrownBy(() -> servicio.cancelar(10L, 1L)).isInstanceOf(TurnoNoCancelableException.class);

        turnoDe(cliente, AHORA.minusDays(1), EstadoTurno.RESERVADO);
        assertThatThrownBy(() -> servicio.cancelar(10L, 1L)).isInstanceOf(TurnoNoCancelableException.class);

        turnoDe(cliente, MARTES_10, EstadoTurno.CANCELADO);
        assertThatThrownBy(() -> servicio.cancelar(10L, 1L)).isInstanceOf(TurnoYaCanceladoException.class);
    }

    @Test
    void elAdministradorCancelaCualquierTurnoReservadoIncluidoUnoPasado() {
        Turno ajeno = turnoDe(cliente, MARTES_10, EstadoTurno.RESERVADO);
        servicio.cancelar(10L, 4L);
        assertThat(ajeno.getEstado()).isEqualTo(EstadoTurno.CANCELADO);

        Turno pasado = turnoDe(cliente, AHORA.minusDays(3), EstadoTurno.RESERVADO);
        servicio.cancelar(10L, 4L);
        assertThat(pasado.getEstado()).isEqualTo(EstadoTurno.CANCELADO);

        turnoDe(cliente, MARTES_10, EstadoTurno.CANCELADO);
        assertThatThrownBy(() -> servicio.cancelar(10L, 4L)).isInstanceOf(TurnoYaCanceladoException.class);
    }

    @Test
    void unPeluqueroNoPuedeCancelar() {
        turnoDe(cliente, MARTES_10, EstadoTurno.RESERVADO);
        assertThatThrownBy(() -> servicio.cancelar(10L, 3L)).isInstanceOf(TurnoNoCancelableException.class);
    }
}
