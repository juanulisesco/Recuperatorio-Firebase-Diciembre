package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.EstadoTurno;
import ar.edu.ipm.ulicut.entity.Turno;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TurnoRepository extends JpaRepository<Turno, Long>, JpaSpecificationExecutor<Turno> {

    boolean existsByPeluqueroIdAndFechaHoraInicioAndEstado(Long peluqueroId, LocalDateTime inicio, EstadoTurno estado);

    boolean existsByHorarioExcepcionalIdAndEstado(Long horarioExcepcionalId, EstadoTurno estado);

    /** Hay un turno reservado del cliente cuyo inicio cae estrictamente entre `desde` y `hasta`. */
    @Query("""
            select count(t) > 0 from Turno t
            where t.cliente.id = :clienteId and t.estado = :estado
              and t.fechaHoraInicio > :desde and t.fechaHoraInicio < :hasta
            """)
    boolean existeReservadoDelClienteEntre(@Param("clienteId") Long clienteId, @Param("estado") EstadoTurno estado,
                                           @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
            select t.horarioExcepcional.id, t.id from Turno t
            where t.horarioExcepcional.id in :ids and t.estado = :estado
            """)
    List<Object[]> buscarTurnosDeHorarios(@Param("ids") List<Long> ids, @Param("estado") EstadoTurno estado);

    @Query("select t.id from Turno t where t.horarioExcepcional.id = :id and t.estado = :estado")
    Optional<Long> buscarTurnoDeHorario(@Param("id") Long horarioExcepcionalId, @Param("estado") EstadoTurno estado);

    @Query("""
            select t.fechaHoraInicio from Turno t
            where t.peluquero.id = :peluqueroId and t.estado = :estado
              and t.fechaHoraInicio >= :desde and t.fechaHoraInicio < :hasta
            """)
    List<LocalDateTime> buscarInicios(@Param("peluqueroId") Long peluqueroId,
                                      @Param("estado") EstadoTurno estado,
                                      @Param("desde") LocalDateTime desde,
                                      @Param("hasta") LocalDateTime hasta);

    @Query("""
            select t from Turno t join fetch t.cliente join fetch t.servicio
            where t.peluquero.id = :peluqueroId and t.estado = :estado
              and t.fechaHoraInicio >= :desde and t.fechaHoraInicio < :hasta
            order by t.fechaHoraInicio
            """)
    List<Turno> buscarAgenda(@Param("peluqueroId") Long peluqueroId,
                             @Param("estado") EstadoTurno estado,
                             @Param("desde") LocalDateTime desde,
                             @Param("hasta") LocalDateTime hasta);

    @Query("""
            select t from Turno t join fetch t.peluquero join fetch t.cliente join fetch t.servicio
            where t.cliente.id = :clienteId
            order by t.fechaHoraInicio desc
            """)
    List<Turno> buscarHistorial(@Param("clienteId") Long clienteId);

    @Query("""
            select t from Turno t join fetch t.peluquero join fetch t.cliente join fetch t.servicio
            where t.id = :id
            """)
    Optional<Turno> buscarConDetalle(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = {"cliente", "peluquero", "servicio"})
    List<Turno> findAll(Specification<Turno> spec, Sort sort);
}
