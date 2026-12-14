package ar.edu.ipm.ulicut.config;

import ar.edu.ipm.ulicut.repository.TokenRevocadoRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
public class JwtConfig {

    public static final String EMISOR = "ulicut";
    public static final String CLAIM_ROLES = "roles";

    @Bean
    public SecretKey claveJwt(PropiedadesUlicut propiedades) {
        return new SecretKeySpec(propiedades.jwtSecreto().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey claveJwt, Clock reloj, TokenRevocadoRepository tokenRevocadoRepository) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(claveJwt)
                .macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator vigencia = new JwtTimestampValidator(Duration.ofSeconds(30));
        vigencia.setClock(reloj);
        OAuth2TokenValidator<Jwt> noRevocado = jwt -> tokenRevocadoRepository.existsById(jwt.getId())
                ? OAuth2TokenValidatorResult.failure(new OAuth2Error("token_revocado", "La sesión fue cerrada.", null))
                : OAuth2TokenValidatorResult.success();
        decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                vigencia, new JwtIssuerValidator(EMISOR), noRevocado));
        return decodificador;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<String> roles = jwt.getClaimAsStringList(CLAIM_ROLES);
            Collection<GrantedAuthority> autoridades = (roles == null ? List.<String>of() : roles).stream()
                    .<GrantedAuthority>map(rol -> new SimpleGrantedAuthority("ROLE_" + rol))
                    .toList();
            return autoridades;
        });
        return convertidor;
    }
}
