package ar.edu.ipm.ulicut.config;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Única fuente de la jornada habitual: lunes a sábado, 10-12 y 14-19, turnos de 1 hora. */
@Component
public class JornadaHabitual {

    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    public static final Duration DURACION = Duration.ofHours(1);

    private static final List<LocalTime> INICIOS = List.of(
            LocalTime.of(10, 0), LocalTime.of(11, 0),
            LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0),
            LocalTime.of(17, 0), LocalTime.of(18, 0));

    private static final List<Franja> FRANJAS = List.of(
            new Franja(LocalTime.of(10, 0), LocalTime.of(12, 0)),
            new Franja(LocalTime.of(14, 0), LocalTime.of(19, 0)));

    public boolean esDiaLaboral(LocalDate fecha) {
        return fecha.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    public List<LocalTime> iniciosDelDia() {
        return INICIOS;
    }

    public boolean esInicioValido(LocalDateTime inicio) {
        return esDiaLaboral(inicio.toLocalDate())
                && inicio.getSecond() == 0
                && inicio.getNano() == 0
                && INICIOS.contains(inicio.toLocalTime());
    }

    /** Indica si [inicio, fin) se superpone con alguna franja de atención habitual (los bordes que solo se tocan no cuentan). */
    public boolean seSolapaConJornada(LocalDateTime inicio, LocalDateTime fin) {
        return Stream.of(inicio.toLocalDate(), fin.toLocalDate()).distinct()
                .filter(this::esDiaLaboral)
                .anyMatch(dia -> FRANJAS.stream().anyMatch(franja ->
                        inicio.isBefore(dia.atTime(franja.fin())) && fin.isAfter(dia.atTime(franja.inicio()))));
    }

    private record Franja(LocalTime inicio, LocalTime fin) {
    }
}
