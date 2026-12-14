package ar.edu.ipm.ulicut.config;

import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import ar.edu.ipm.ulicut.service.CreadorUsuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Crea el administrador una sola vez; nunca modifica uno existente. */
@Component
public class AdministradorInicialInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicialInicializador.class);

    private final UsuarioRepository usuarioRepository;
    private final CreadorUsuario creadorUsuario;
    private final PropiedadesUlicut propiedades;

    public AdministradorInicialInicializador(UsuarioRepository usuarioRepository, CreadorUsuario creadorUsuario,
                                             PropiedadesUlicut propiedades) {
        this.usuarioRepository = usuarioRepository;
        this.creadorUsuario = creadorUsuario;
        this.propiedades = propiedades;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByEsAdminTrue()) {
            return;
        }
        creadorUsuario.crear(propiedades.adminNombre(), propiedades.adminApellido(),
                propiedades.adminEmail(), propiedades.adminContrasenia(), false, true);
        log.info("Cuenta de administrador inicial creada ({}).", propiedades.adminEmail());
    }
}
