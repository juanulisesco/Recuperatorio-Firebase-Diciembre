package ar.edu.ipm.ulicut.entity;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "turnos")
public class Turno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "peluquero_id", nullable = false)
    private Usuario peluquero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private Servicio servicio;

    /** Nulo para turnos de la jornada habitual. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "horario_excepcional_id")
    private HorarioExcepcional horarioExcepcional;

    @Column(name = "fecha_hora_inicio", nullable = false)
    private LocalDateTime fechaHoraInicio;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoTurno estado;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected Turno() {
    }

    public Turno(Usuario cliente, Usuario peluquero, Servicio servicio,
                 LocalDateTime fechaHoraInicio, BigDecimal precio) {
        this.cliente = cliente;
        this.peluquero = peluquero;
        this.servicio = servicio;
        this.fechaHoraInicio = fechaHoraInicio;
        this.precio = precio;
        this.estado = EstadoTurno.RESERVADO;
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

    public Long getId() {
        return id;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public Usuario getPeluquero() {
        return peluquero;
    }

    public Servicio getServicio() {
        return servicio;
    }

    public LocalDateTime getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public EstadoTurno getEstado() {
        return estado;
    }

    public void cancelar() {
        this.estado = EstadoTurno.CANCELADO;
    }

    public void asociarHorarioExcepcional(HorarioExcepcional horarioExcepcional) {
        this.horarioExcepcional = horarioExcepcional;
    }
}
