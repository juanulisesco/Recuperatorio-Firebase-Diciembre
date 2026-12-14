package ar.edu.ipm.ulicut.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Configuración propia del entorno; si falta una obligatoria el arranque falla nombrándola. */
@Validated
@ConfigurationProperties(prefix = "ulicut")
public record PropiedadesUlicut(
        @NotBlank @Size(min = 32, message = "debe tener al menos 32 caracteres") String jwtSecreto,
        @NotBlank @Email String adminEmail,
        @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String adminContrasenia,
        @DefaultValue("Administrador") String adminNombre,
        @DefaultValue("Ulicut") String adminApellido,
        @DefaultValue("http://localhost:5173") List<String> corsOrigenes,
        @DefaultValue("desconocida") String version) {
}
