package pe.edu.upt.epis.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.common.security.JwtUsuarioAuthentication;
import pe.edu.upt.epis.common.security.Rol;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;

/**
 * Seguridad en el borde: el gateway es un OAuth2 Resource Server reactivo. Toda ruta /api/** exige un JWT válido
 * (firma, emisor, vencimiento) salvo el login; los tokens con rol SERVICIO son internos y nunca se aceptan desde fuera.
 * El token llega intacto a los microservicios, que lo vuelven a validar y aplican los roles.
 */
@Configuration
@EnableWebFluxSecurity
public class SeguridadGatewayConfig {

    /** Roles que pueden entrar desde fuera: los de las personas, nunca SERVICIO. */
    static final EnumSet<Rol> ROLES_EXTERNOS = EnumSet.of(Rol.ESTUDIANTE, Rol.DOCENTE, Rol.ADMINISTRADOR);

    @Bean
    JwtService jwtService(@Value("${app.jwt.secret}") String secret) {
        return new JwtService(secret, 0);
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(JwtService jwtService) {
        return jwtService.decodificadorReactivo(ROLES_EXTERNOS);
    }

    @Bean
    SecurityWebFilterChain seguridad(ServerHttpSecurity http) {
        ServerAuthenticationEntryPoint noAutenticado = noAutenticado();
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(a -> a
                        .pathMatchers("/api/auth/login").permitAll()
                        .pathMatchers("/api/**").authenticated()
                        // cliente web, Swagger y health
                        .anyExchange().permitAll())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(
                                new ReactiveJwtAuthenticationConverterAdapter(JwtUsuarioAuthentication::new)))
                        .authenticationEntryPoint(noAutenticado))
                .exceptionHandling(e -> e.authenticationEntryPoint(noAutenticado))
                .build();
    }

    /**
     * 401 con WWW-Authenticate: Bearer (RFC 6750) y cuerpo JSON. Se arma aquí porque el entry point estándar de
     * WebFlux completa la respuesta y ya no deja escribir el cuerpo.
     */
    static ServerAuthenticationEntryPoint noAutenticado() {
        return (exchange, ex) -> Mono.defer(() -> {
            boolean tokenInvalido = ex instanceof InvalidBearerTokenException;
            var respuesta = exchange.getResponse();
            respuesta.setStatusCode(HttpStatus.UNAUTHORIZED);
            respuesta.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE,
                    tokenInvalido ? "Bearer error=\"invalid_token\"" : "Bearer");
            respuesta.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String mensaje = tokenInvalido ? "Token inválido o vencido" : "No autenticado";
            DataBuffer cuerpo = respuesta.bufferFactory()
                    .wrap(("{\"error\":\"" + mensaje + "\"}").getBytes(StandardCharsets.UTF_8));
            return respuesta.writeWith(Mono.just(cuerpo));
        });
    }
}
