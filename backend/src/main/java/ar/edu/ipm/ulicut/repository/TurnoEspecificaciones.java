package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.Turno;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Filtros opcionales del listado de turnos del administrador. */
public final class TurnoEspecificaciones {

    private TurnoEspecificaciones() {
    }

    public static Specification<Turno> filtrar(Long peluqueroId, Long clienteId, LocalDate fecha, EstadoTurno estado) {
        return (root, consulta, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (peluqueroId != null) {
                predicados.add(cb.equal(root.get("peluquero").get("id"), peluqueroId));
            }
            if (clienteId != null) {
                predicados.add(cb.equal(root.get("cliente").get("id"), clienteId));
            }
            if (fecha != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fechaHoraInicio"), fecha.atStartOfDay()));
                predicados.add(cb.lessThan(root.<LocalDateTime>get("fechaHoraInicio"), fecha.plusDays(1).atStartOfDay()));
            }
            if (estado != null) {
                predicados.add(cb.equal(root.get("estado"), estado));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }
}
