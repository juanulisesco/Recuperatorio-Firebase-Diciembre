package ar.edu.ipm.ulicut.integration;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Verifica que las migraciones V1 y V2 dejan las restricciones de integridad en PostgreSQL. */
class EsquemaBaseDatosIT extends BaseIntegracionTest {

    private void usuario(String email, boolean peluquero, boolean admin) {
        jdbc.update("""
                INSERT INTO usuarios (nombre, apellido, email, contrasenia_hash, es_peluquero, es_admin,
                                      creado_en, actualizado_en)
                VALUES ('N', 'A', ?, 'hash', ?, ?, now(), now())
                """, email, peluquero, admin);
    }

    private void turno(long cliente, long peluquero, String inicio, String estado) {
        jdbc.update("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    creado_en, actualizado_en)
                VALUES (?, ?, 1, ?::timestamp, 20000, ?, now(), now())
                """, cliente, peluquero, inicio, estado);
    }

    @Test
    void elCatalogoDeServiciosSeSiembraConSusPrecios() {
        assertThat(jdbc.queryForList("SELECT nombre || ':' || precio::int FROM servicios ORDER BY id", String.class))
                .containsExactly("Corte de pelo:20000", "Barba:15000", "Corte y Barba:25000");
    }

    @Test
    void elEmailEsUnicoSinDistinguirMayusculasYSeGuardaEnMinusculas() {
        usuario("ana@x.com", false, false);
        assertThatThrownBy(() -> usuario("ANA@x.com", false, false)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> usuario("Mixto@x.com", false, false)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void haySoloUnAdministradorYNingunaCuentaEsAdministradorYPeluquero() {
        usuario("adm1@x.com", false, true);
        assertThatThrownBy(() -> usuario("adm2@x.com", false, true)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> usuario("mix@x.com", true, true)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void noPermiteDobleReservaDelPeluqueroNiTurnosSimultaneosDelClienteSalvoCancelados() {
        usuario("c1@x.com", false, false);
        usuario("c2@x.com", false, false);
        usuario("p1@x.com", true, false);
        usuario("p2@x.com", true, false);

        turno(1, 3, "2030-01-07 10:00", "RESERVADO");
        assertThatThrownBy(() -> turno(2, 3, "2030-01-07 10:00", "RESERVADO"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> turno(1, 4, "2030-01-07 10:00", "RESERVADO"))
                .isInstanceOf(DataIntegrityViolationException.class);

        turno(2, 3, "2030-01-07 10:00", "CANCELADO");
        turno(1, 4, "2030-01-07 11:00", "RESERVADO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM turnos", Integer.class)).isEqualTo(3);
    }

    @Test
    void unClienteNoPuedeTenerTurnosQueSeSolapenPorIntervalo() {
        usuario("c1@x.com", false, false);
        usuario("p1@x.com", true, false);
        usuario("p2@x.com", true, false);
        turno(1, 2, "2030-01-07 20:00", "RESERVADO");
        assertThatThrownBy(() -> turno(1, 3, "2030-01-07 20:30", "RESERVADO"))
                .isInstanceOf(DataIntegrityViolationException.class);
        turno(1, 3, "2030-01-07 21:00", "RESERVADO");
    }

    private void horario(long peluquero, String inicio, String fin, boolean activo) {
        jdbc.update("""
                INSERT INTO horarios_excepcionales (peluquero_id, fecha_hora_inicio, fecha_hora_fin, activo,
                                                    creado_en, actualizado_en)
                VALUES (?, ?::timestamp, ?::timestamp, ?, now(), now())
                """, peluquero, inicio, fin, activo);
    }

    @Test
    void losHorariosExcepcionalesActivosDeUnPeluqueroNoSePuedenSolapar() {
        usuario("p1@x.com", true, false);
        usuario("p2@x.com", true, false);
        horario(1, "2030-01-06 20:00", "2030-01-06 21:00", true);
        assertThatThrownBy(() -> horario(1, "2030-01-06 20:30", "2030-01-06 21:30", true))
                .isInstanceOf(DataIntegrityViolationException.class);
        horario(1, "2030-01-06 21:00", "2030-01-06 22:00", true);
        horario(2, "2030-01-06 20:30", "2030-01-06 21:30", true);
        horario(1, "2030-01-06 20:15", "2030-01-06 21:15", false);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM horarios_excepcionales", Integer.class)).isEqualTo(4);
    }

    @Test
    void unHorarioExcepcionalDuraExactamenteUnaHoraYSeIndicaEnMinutos() {
        usuario("p1@x.com", true, false);
        assertThatThrownBy(() -> horario(1, "2030-01-06 20:00", "2030-01-06 21:30", true))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> horario(1, "2030-01-06 20:00:30", "2030-01-06 21:00:30", true))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void soloUnTurnoReservadoPorHorarioExcepcional() {
        usuario("c1@x.com", false, false);
        usuario("c2@x.com", false, false);
        usuario("p1@x.com", true, false);
        horario(3, "2030-01-06 20:00", "2030-01-06 21:00", true);
        jdbc.update("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    horario_excepcional_id, creado_en, actualizado_en)
                VALUES (1, 3, 1, '2030-01-06 20:00', 20000, 'RESERVADO', 1, now(), now())""");
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    horario_excepcional_id, creado_en, actualizado_en)
                VALUES (2, 3, 1, '2030-01-06 20:00', 20000, 'RESERVADO', 1, now(), now())"""))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rechazaEstadosInvalidosYPreciosNoPositivos() {
        usuario("c1@x.com", false, false);
        usuario("p1@x.com", true, false);
        assertThatThrownBy(() -> turno(1, 2, "2030-01-07 10:00", "REALIZADO"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO turnos (cliente_id, peluquero_id, servicio_id, fecha_hora_inicio, precio, estado,
                                    creado_en, actualizado_en)
                VALUES (1, 2, 1, '2030-01-07 10:00', 0, 'RESERVADO', now(), now())"""))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
