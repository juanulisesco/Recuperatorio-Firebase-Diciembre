package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.dto.ServicioRespuesta;
import ar.edu.ipm.ulicut.repository.ServicioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final Mapeador mapeador;

    public ServicioService(ServicioRepository servicioRepository, Mapeador mapeador) {
        this.servicioRepository = servicioRepository;
        this.mapeador = mapeador;
    }

    @Transactional(readOnly = true)
    public List<ServicioRespuesta> listar() {
        return servicioRepository.findAllByOrderByIdAsc().stream().map(mapeador::servicio).toList();
    }
}
