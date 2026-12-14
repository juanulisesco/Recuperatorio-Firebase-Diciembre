package ar.edu.ipm.ulicut.repository;

import ar.edu.ipm.ulicut.entity.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEsAdminTrue();

    List<Usuario> findByEsPeluqueroTrueOrderByApellidoAscNombreAsc();

    List<Usuario> findByEsPeluqueroFalseAndEsAdminFalseOrderByApellidoAscNombreAsc();

    List<Usuario> findByEsAdminFalseOrderByApellidoAscNombreAsc();
}
