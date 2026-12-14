package ar.edu.ipm.ulicut.entity;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Horario de 1 hora fuera de la jornada habitual; el estado libre/reservado se deriva del turno asociado. */
@Entity
@Table(name = "horarios_excepcionales")
public class HorarioExcepcional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "peluquero_id", nullable = false)
    private Usuario peluquero;

    @Column(name = "fecha_hora_inicio", nullable = false)
    private LocalDateTime fechaHoraInicio;

    @Column(name = "fecha_hora_fin", nullable = false)
    private LocalDateTime fechaHoraFin;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected HorarioExcepcional() {
    }

    public HorarioExcepcional(Usuario peluquero, LocalDateTime fechaHoraInicio) {
        reprogramar(peluquero, fechaHoraInicio);
    }

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now(JornadaHabitual.ZONA);
        creadoEn = ahora;
        actualizadoEn = ahora;
    }

    @PreUpdate
    void alActualizar() {
        actualizadoEn = LocalDateTime.now(JornadaHabitual.ZONA);
    }

    public final void reprogramar(Usuario peluquero, LocalDateTime fechaHoraInicio) {
        this.peluquero = peluquero;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraFin = fechaHoraInicio.plus(JornadaHabitual.DURACION);
    }

    public void darDeBaja() {
        this.activo = false;
    }

    public Long getId() {
        return id;
    }

    public Usuario getPeluquero() {
        return peluquero;
    }

    public LocalDateTime getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public LocalDateTime getFechaHoraFin() {
        return fechaHoraFin;
    }

    public boolean isActivo() {
        return activo;
    }
}
