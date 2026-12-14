package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.Servicio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findAllByOrderByIdAsc();
}
