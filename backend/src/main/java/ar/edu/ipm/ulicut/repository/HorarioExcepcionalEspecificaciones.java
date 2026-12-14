package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Filtros opcionales del listado de horarios excepcionales; siempre solo los activos. */
public final class HorarioExcepcionalEspecificaciones {

    private HorarioExcepcionalEspecificaciones() {
    }

    public static Specification<HorarioExcepcional> filtrar(Long peluqueroId, LocalDate fecha) {
        return (root, consulta, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            predicados.add(cb.isTrue(root.get("activo")));
            if (peluqueroId != null) {
                predicados.add(cb.equal(root.get("peluquero").get("id"), peluqueroId));
            }
            if (fecha != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fechaHoraInicio"), fecha.atStartOfDay()));
                predicados.add(cb.lessThan(root.<LocalDateTime>get("fechaHoraInicio"), fecha.plusDays(1).atStartOfDay()));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }
}
