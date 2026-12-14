package ar.edu.ipm.ulicut.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class EstadoRepository {

    private static final Logger log = LoggerFactory.getLogger(EstadoRepository.class);

    private final JdbcTemplate jdbc;

    public EstadoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Consulta mínima a PostgreSQL; nunca propaga el detalle del fallo. */
    public boolean verificarConexion() {
        try {
            return Integer.valueOf(1).equals(jdbc.queryForObject("SELECT 1", Integer.class));
        } catch (RuntimeException e) {
            log.warn("La verificación de la base de datos falló: {}", e.getClass().getSimpleName());
            return false;
        }
    }
}
