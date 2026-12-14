package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.HorarioExcepcional;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HorarioExcepcionalRepository
        extends JpaRepository<HorarioExcepcional, Long>, JpaSpecificationExecutor<HorarioExcepcional> {

    /** Bloquea la fila para serializar modificaciones, bajas y reservas del mismo horario. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HorarioExcepcional h join fetch h.peluquero where h.id = :id and h.activo = true")
    Optional<HorarioExcepcional> buscarActivoConBloqueo(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select h from HorarioExcepcional h
            where h.peluquero.id = :peluqueroId and h.fechaHoraInicio = :inicio and h.activo = true
            """)
    Optional<HorarioExcepcional> buscarActivoPorPeluqueroEInicioConBloqueo(@Param("peluqueroId") Long peluqueroId,
                                                                          @Param("inicio") LocalDateTime inicio);

    @Query("select h from HorarioExcepcional h join fetch h.peluquero where h.id = :id and h.activo = true")
    Optional<HorarioExcepcional> buscarActivo(@Param("id") Long id);

    @Query("""
            select count(h) > 0 from HorarioExcepcional h
            where h.peluquero.id = :peluqueroId and h.activo = true and h.id <> :excluirId
              and h.fechaHoraInicio < :fin and h.fechaHoraFin > :inicio
            """)
    boolean existeActivoSolapado(@Param("peluqueroId") Long peluqueroId, @Param("inicio") LocalDateTime inicio,
                                 @Param("fin") LocalDateTime fin, @Param("excluirId") Long excluirId);

    /** Horarios activos y sin turno reservado de un peluquero que comienzan en [desde, hasta). */
    @Query("""
            select h from HorarioExcepcional h
            where h.peluquero.id = :peluqueroId and h.activo = true
              and h.fechaHoraInicio >= :desde and h.fechaHoraInicio < :hasta
              and not exists (select t.id from Turno t where t.horarioExcepcional = h and t.estado = :reservado)
            order by h.fechaHoraInicio
            """)
    List<HorarioExcepcional> buscarLibres(@Param("peluqueroId") Long peluqueroId,
                                          @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                                          @Param("reservado") EstadoTurno reservado);

    @Override
    @EntityGraph(attributePaths = "peluquero")
    List<HorarioExcepcional> findAll(Specification<HorarioExcepcional> spec, Sort sort);
}
