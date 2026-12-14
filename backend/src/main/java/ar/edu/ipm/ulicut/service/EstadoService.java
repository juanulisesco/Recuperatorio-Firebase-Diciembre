package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.PropiedadesUlicut;
import ar.edu.ipm.ulicut.repository.EstadoRepository;
import org.springframework.stereotype.Service;

@Service
public class EstadoService {

    /** Estado del backend: `operativo` solo si puede operar con sus datos. */
    public record Estado(boolean operativo, String version) {
    }

    private final EstadoRepository estadoRepository;
    private final PropiedadesUlicut propiedades;

    public EstadoService(EstadoRepository estadoRepository, PropiedadesUlicut propiedades) {
        this.estadoRepository = estadoRepository;
        this.propiedades = propiedades;
    }

    public Estado obtener() {
        return new Estado(estadoRepository.verificarConexion(), propiedades.version());
    }
}
