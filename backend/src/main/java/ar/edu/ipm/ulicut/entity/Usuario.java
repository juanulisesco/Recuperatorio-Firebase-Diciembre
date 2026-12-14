package ar.edu.ipm.ulicut.entity;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String apellido;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "contrasenia_hash", nullable = false, length = 100)
    private String contraseniaHash;

    @Column(name = "es_peluquero", nullable = false)
    private boolean esPeluquero;

    @Column(name = "es_admin", nullable = false)
    private boolean esAdmin;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected Usuario() {
    }

    public Usuario(String nombre, String apellido, String email, String contraseniaHash,
                   boolean esPeluquero, boolean esAdmin) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.contraseniaHash = contraseniaHash;
        this.esPeluquero = esPeluquero;
        this.esAdmin = esAdmin;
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

    public Rol getRol() {
        if (esAdmin) {
            return Rol.ADMIN;
        }
        return esPeluquero ? Rol.PELUQUERO : Rol.CLIENTE;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getEmail() {
        return email;
    }

    public String getContraseniaHash() {
        return contraseniaHash;
    }

    public void setContraseniaHash(String contraseniaHash) {
        this.contraseniaHash = contraseniaHash;
    }

    public boolean isEsPeluquero() {
        return esPeluquero;
    }

    public boolean isEsAdmin() {
        return esAdmin;
    }
}
