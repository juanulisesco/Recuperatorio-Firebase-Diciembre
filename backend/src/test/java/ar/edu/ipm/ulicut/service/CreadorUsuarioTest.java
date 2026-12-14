package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.EmailDuplicadoException;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreadorUsuarioTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final BCryptPasswordEncoder codificador = new BCryptPasswordEncoder();

    private CreadorUsuario creador() {
        return new CreadorUsuario(usuarioRepository, codificador);
    }

    @Test
    void normalizaElEmailYGuardaSoloElHashDeLaContrasenia() {
        when(usuarioRepository.existsByEmail("ana@correo.com")).thenReturn(false);
        when(usuarioRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        creador().crear("  Ana ", " García ", "  ANA@Correo.com ", "Clave12345", false, false);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(captor.capture());
        Usuario guardado = captor.getValue();
        assertThat(guardado.getEmail()).isEqualTo("ana@correo.com");
        assertThat(guardado.getNombre()).isEqualTo("Ana");
        assertThat(guardado.getContraseniaHash()).isNotEqualTo("Clave12345");
        assertThat(codificador.matches("Clave12345", guardado.getContraseniaHash())).isTrue();
        assertThat(guardado.isEsPeluquero()).isFalse();
        assertThat(guardado.isEsAdmin()).isFalse();
    }

    @Test
    void rechazaUnEmailYaRegistrado() {
        when(usuarioRepository.existsByEmail("ana@correo.com")).thenReturn(true);
        assertThatThrownBy(() -> creador().crear("Ana", "G", "ANA@correo.com", "Clave12345", false, false))
                .isInstanceOf(EmailDuplicadoException.class);
        verify(usuarioRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }
}
