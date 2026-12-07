package pe.edu.upt.epis.common.security;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import pe.edu.upt.epis.common.web.ApiExceptionHandler;

import java.util.EnumSet;

/**
 * Cada microservicio es un OAuth2 Resource Server stateless: Spring Security lee el Bearer, lo valida con el
 * {@link JwtDecoder} (firma HS256, emisor, vencimiento y rol) y aplica los roles con @PreAuthorize.
 * Incluye la documentación OpenAPI con esquema Bearer.
 */
@Configuration
@EnableMethodSecurity
@Import(ApiExceptionHandler.class)
public class SeguridadConfig {

    @Bean
    JwtService jwtService(@Value("${app.jwt.secret}") String secret,
                          @Value("${app.jwt.expiracion-minutos:60}") long expiracionMinutos) {
        return new JwtService(secret, expiracionMinutos);
    }

    /** Acepta todos los roles, también SERVICIO (llamadas entre microservicios; el gateway lo bloquea desde fuera). */
    @Bean
    JwtDecoder jwtDecoder(JwtService jwtService) {
        return jwtService.decodificador(EnumSet.allOf(Rol.class));
    }

    /**
     * CSRF desactivado a propósito: el ataque CSRF abusa de credenciales que el navegador envía solo (cookies o
     * sesión). Aquí no hay sesión (STATELESS) ni cookies de autenticación; el JWT viaja en la cabecera
     * Authorization, que una página ajena no puede añadir. Revisado: seguro en esta API.
     */
    @Bean
    @SuppressWarnings("java:S4502")
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint noAutenticado = noAutenticado();
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        // la página de error conserva el código original (403, 404…) en vez de pedir token otra vez
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/actuator/health/**", "/api/auth/login").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(JwtUsuarioAuthentication::new))
                        .authenticationEntryPoint(noAutenticado))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(noAutenticado)
                        .accessDeniedHandler((req, res, ex) -> {
                            res.setStatus(403);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.setCharacterEncoding("UTF-8");
                            res.getWriter().write("{\"error\":\"No tienes permiso para esta operación\"}");
                        }));
        return http.build();
    }

    /** 401 con la cabecera estándar WWW-Authenticate: Bearer (RFC 6750) y un cuerpo JSON como el resto de errores. */
    static AuthenticationEntryPoint noAutenticado() {
        BearerTokenAuthenticationEntryPoint estandar = new BearerTokenAuthenticationEntryPoint();
        return (req, res, ex) -> {
            estandar.commence(req, res, ex);
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.setCharacterEncoding("UTF-8");
            res.getWriter().write("{\"error\":\"" + mensaje(ex) + "\"}");
        };
    }

    static String mensaje(AuthenticationException ex) {
        return ex instanceof InvalidBearerTokenException ? "Token inválido o vencido" : "No autenticado";
    }

    @Bean
    OpenAPI openAPI(@Value("${spring.application.name}") String nombre) {
        return new OpenAPI()
                .info(new Info().title(nombre).version("1.0.0")
                        .description("Sistema de Reportes de Notas y Notificación Académica por Telegram"))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"))
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
