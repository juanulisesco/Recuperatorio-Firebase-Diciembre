package ar.edu.ipm.ulicut.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * API sin estado con JWT. Los roles de cada endpoint se declaran aquí, en un solo lugar, y se aplican antes
 * de validar el cuerpo de la solicitud; todo lo no declarado exige solo estar autenticado.
 */
@Configuration
public class SeguridadConfig {

    @Bean
    public PasswordEncoder codificadorContrasenias() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain cadenaDeSeguridad(HttpSecurity http, JwtAuthenticationConverter convertidor,
                                                 ManejadorSeguridadJson manejador,
                                                 @Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerHabilitado)
            throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> { })
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(acceso -> {
                    acceso.requestMatchers(HttpMethod.POST, "/api/clientes", "/api/sesiones").permitAll();
                    acceso.requestMatchers(HttpMethod.GET, "/", "/health").permitAll();
                    acceso.requestMatchers("/error").permitAll();
                    if (swaggerHabilitado) {
                        acceso.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll();
                    }
                    acceso.requestMatchers(HttpMethod.GET, "/api/clientes", "/api/usuarios", "/api/turnos").hasRole("ADMIN");
                    acceso.requestMatchers(HttpMethod.POST, "/api/peluqueros").hasRole("ADMIN");
                    acceso.requestMatchers("/api/horarios-excepcionales", "/api/horarios-excepcionales/**").hasRole("ADMIN");
                    acceso.requestMatchers(HttpMethod.GET, "/api/turnos/mios").hasRole("CLIENTE");
                    acceso.requestMatchers(HttpMethod.GET, "/api/turnos/agenda").hasRole("PELUQUERO");
                    acceso.requestMatchers(HttpMethod.POST, "/api/turnos", "/api/turnos/*/cancelacion")
                            .hasAnyRole("CLIENTE", "ADMIN");
                    acceso.requestMatchers(HttpMethod.GET, "/api/peluqueros/*/horarios-disponibles")
                            .hasAnyRole("CLIENTE", "ADMIN");
                    acceso.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor))
                        .authenticationEntryPoint(manejador)
                        .accessDeniedHandler(manejador))
                .exceptionHandling(e -> e.authenticationEntryPoint(manejador).accessDeniedHandler(manejador));
        return http.build();
    }

    @Bean("corsConfigurationSource")
    public CorsConfigurationSource configuracionCors(PropiedadesUlicut propiedades) {
        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(propiedades.corsOrigenes());
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuracion.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", configuracion);
        return fuente;
    }
}
