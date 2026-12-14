package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.dto.CambioContraseniaSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.RecursoNoEncontradoException;
import ar.edu.ipm.ulicut.exception.ValidacionException;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder codificador;
    private final Mapeador mapeador;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder codificador, Mapeador mapeador) {
        this.usuarioRepository = usuarioRepository;
        this.codificador = codificador;
        this.mapeador = mapeador;
    }

    @Transactional(readOnly = true)
    public UsuarioRespuesta obtenerPerfil(Long usuarioId) {
        return mapeador.usuario(cargar(usuarioId));
    }

    @Transactional(readOnly = true)
    public List<UsuarioRespuesta> listarUsuarios() {
        return usuarioRepository.findByEsAdminFalseOrderByApellidoAscNombreAsc().stream()
                .map(mapeador::usuario).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioRespuesta> listarClientes() {
        return usuarioRepository.findByEsPeluqueroFalseAndEsAdminFalseOrderByApellidoAscNombreAsc().stream()
                .map(mapeador::usuario).toList();
    }

    @Transactional
    public void cambiarContrasenia(Long usuarioId, CambioContraseniaSolicitud solicitud) {
        Usuario usuario = cargar(usuarioId);
        if (!codificador.matches(solicitud.contraseniaActual(), usuario.getContraseniaHash())) {
            throw new ValidacionException("La contraseña actual no es correcta.");
        }
        usuario.setContraseniaHash(codificador.encode(solicitud.contraseniaNueva()));
    }

    private Usuario cargar(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no existe."));
    }
}
