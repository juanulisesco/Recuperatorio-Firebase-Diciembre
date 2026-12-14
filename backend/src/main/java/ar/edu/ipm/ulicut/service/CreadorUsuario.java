package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.EmailDuplicadoException;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Punto único de alta de cuentas: normaliza el email, hashea la contraseña y exige email único. */
@Component
public class CreadorUsuario {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder codificador;

    public CreadorUsuario(UsuarioRepository usuarioRepository, PasswordEncoder codificador) {
        this.usuarioRepository = usuarioRepository;
        this.codificador = codificador;
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public Usuario crear(String nombre, String apellido, String email, String contrasenia,
                         boolean esPeluquero, boolean esAdmin) {
        String emailNormalizado = normalizarEmail(email);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new EmailDuplicadoException();
        }
        Usuario usuario = new Usuario(nombre.trim(), apellido.trim(), emailNormalizado,
                codificador.encode(contrasenia), esPeluquero, esAdmin);
        try {
            return usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new EmailDuplicadoException();
        }
    }
}
