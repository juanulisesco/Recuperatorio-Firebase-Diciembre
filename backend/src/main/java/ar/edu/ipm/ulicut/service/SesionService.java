package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.config.JornadaHabitual;
import ar.edu.ipm.ulicut.config.JwtConfig;
import ar.edu.ipm.ulicut.dto.InicioSesionSolicitud;
import ar.edu.ipm.ulicut.dto.SesionRespuesta;
import ar.edu.ipm.ulicut.entity.TokenRevocado;
import ar.edu.ipm.ulicut.entity.Usuario;
import ar.edu.ipm.ulicut.exception.CredencialesInvalidasException;
import ar.edu.ipm.ulicut.repository.TokenRevocadoRepository;
import ar.edu.ipm.ulicut.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SesionService {

    private static final Logger log = LoggerFactory.getLogger(SesionService.class);
    static final Duration VIGENCIA = Duration.ofHours(8);

    private final UsuarioRepository usuarioRepository;
    private final TokenRevocadoRepository tokenRevocadoRepository;
    private final PasswordEncoder codificador;
    private final JwtEncoder jwtEncoder;
    private final Mapeador mapeador;
    private final Clock reloj;
    private final String hashFicticio;

    public SesionService(UsuarioRepository usuarioRepository, TokenRevocadoRepository tokenRevocadoRepository,
                         PasswordEncoder codificador, JwtEncoder jwtEncoder, Mapeador mapeador, Clock reloj) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRevocadoRepository = tokenRevocadoRepository;
        this.codificador = codificador;
        this.jwtEncoder = jwtEncoder;
        this.mapeador = mapeador;
        this.reloj = reloj;
        // Se compara contra un hash ficticio cuando el email no existe, para no revelar su existencia por tiempos.
        this.hashFicticio = codificador.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public SesionRespuesta iniciarSesion(InicioSesionSolicitud solicitud) {
        Usuario usuario = usuarioRepository.findByEmail(CreadorUsuario.normalizarEmail(solicitud.email())).orElse(null);
        String hash = usuario != null ? usuario.getContraseniaHash() : hashFicticio;
        boolean coincide = codificador.matches(solicitud.contrasenia(), hash);
        if (usuario == null || !coincide) {
            log.info("Inicio de sesión fallido.");
            throw new CredencialesInvalidasException();
        }
        Instant ahora = reloj.instant();
        Instant vencimiento = ahora.plus(VIGENCIA);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.EMISOR)
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(ahora)
                .expiresAt(vencimiento)
                .id(UUID.randomUUID().toString())
                .claim(JwtConfig.CLAIM_ROLES, List.of(usuario.getRol().name()))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new SesionRespuesta(token, LocalDateTime.ofInstant(vencimiento, JornadaHabitual.ZONA),
                mapeador.usuario(usuario));
    }

    /** Revoca el token hasta su vencimiento para que no pueda seguir usándose. */
    @Transactional
    public void cerrarSesion(String jti, Instant vencimiento) {
        if (!tokenRevocadoRepository.existsById(jti)) {
            tokenRevocadoRepository.save(new TokenRevocado(jti, LocalDateTime.ofInstant(vencimiento, JornadaHabitual.ZONA)));
        }
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void purgarTokensVencidos() {
        int eliminados = tokenRevocadoRepository.purgarVencidos(LocalDateTime.now(reloj));
        if (eliminados > 0) {
            log.debug("Tokens revocados vencidos eliminados: {}", eliminados);
        }
    }
}
