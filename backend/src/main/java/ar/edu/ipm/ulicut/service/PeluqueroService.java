package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.dto.PersonaResumen;
import ar.edu.ipm.ulicut.dto.RegistroSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PeluqueroService {

    private final UsuarioRepository usuarioRepository;
    private final CreadorUsuario creadorUsuario;
    private final Mapeador mapeador;

    public PeluqueroService(UsuarioRepository usuarioRepository, CreadorUsuario creadorUsuario, Mapeador mapeador) {
        this.usuarioRepository = usuarioRepository;
        this.creadorUsuario = creadorUsuario;
        this.mapeador = mapeador;
    }

    @Transactional(readOnly = true)
    public List<PersonaResumen> listarResumen() {
        return usuarioRepository.findByEsPeluqueroTrueOrderByApellidoAscNombreAsc().stream()
                .map(mapeador::persona).toList();
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPeluqueroValido(Long id) {
        return usuarioRepository.findById(id)
                .filter(Usuario::isEsPeluquero)
                .orElseThrow(() -> new RecursoNoEncontradoException("El peluquero indicado no existe."));
    }

    /** Solo el administrador puede llamarlo (lo garantiza el controlador). */
    @Transactional
    public UsuarioRespuesta crear(RegistroSolicitud solicitud) {
        return mapeador.usuario(creadorUsuario.crear(solicitud.nombre(), solicitud.apellido(),
                solicitud.email(), solicitud.contrasenia(), true, false));
    }
}
