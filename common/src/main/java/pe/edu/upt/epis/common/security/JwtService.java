package pe.edu.upt.epis.common.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Tokens JWT del sistema (HS256), con las piezas estándar de Spring Security OAuth2:
 * los emite con {@link NimbusJwtEncoder} y los valida con un {@link JwtDecoder} que comprueba firma, emisor (iss),
 * vencimiento (exp) y que el rol exista. Gateway y microservicios actúan como OAuth2 Resource Server con este decoder.
 */
public class JwtService {

    /** Emisor (claim iss) de todos los tokens del sistema; se rechaza cualquier otro. */
    public static final String EMISOR = "epis-upt-reportes-notificaciones";
    static final String CLAIM_ROL = "rol";
    static final String CLAIM_CODIGO = "codigoEstudiante";
    private static final long EXPIRACION_SERVICIO_MIN = 5;
    private static final int BYTES_MINIMOS = 32;   // HS256 exige una clave de 256 bits

    private final SecretKey clave;
    private final JwtEncoder encoder;
    private final long expiracionMinutos;
    private final Clock reloj;
    private final JwtDecoder decoderCompleto;

    public JwtService(String secret, long expiracionMinutos) {
        this(secret, expiracionMinutos, Clock.systemUTC());
    }

    /** El reloj solo cambia la hora de emisión (iat/exp); la validación usa siempre la hora real. */
    public JwtService(String secret, long expiracionMinutos, Clock reloj) {
        byte[] bytes = Objects.requireNonNull(secret, "app.jwt.secret").getBytes(StandardCharsets.UTF_8);
        if (bytes.length < BYTES_MINIMOS) {
            throw new IllegalArgumentException("app.jwt.secret (JWT_SECRET) debe tener al menos " + BYTES_MINIMOS
                    + " bytes para firmar con HS256");
        }
        this.clave = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        this.expiracionMinutos = expiracionMinutos;
        this.reloj = Objects.requireNonNull(reloj, "reloj");
        this.decoderCompleto = decodificador(EnumSet.allOf(Rol.class));
    }

    public String generar(String username, String rol, String codigoEstudiante) {
        return construir(username, rol, codigoEstudiante, expiracionMinutos);
    }

    /** Token de corta duración para llamadas internas entre microservicios. */
    public String tokenServicio(String nombreServicio) {
        return construir(nombreServicio, Rol.SERVICIO.name(), null, EXPIRACION_SERVICIO_MIN);
    }

    /** Decoder para un Resource Server servlet que acepta los roles indicados. */
    public JwtDecoder decodificador(Set<Rol> rolesAceptados) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(validador(rolesAceptados));
        return decoder;
    }

    /** Decoder para un Resource Server reactivo (gateway) que acepta los roles indicados. */
    public ReactiveJwtDecoder decodificadorReactivo(Set<Rol> rolesAceptados) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(validador(rolesAceptados));
        return decoder;
    }

    /** Valida el token completo (firma, emisor, vencimiento y rol). */
    public Optional<JwtUsuario> validar(String token) {
        try {
            return Optional.of(JwtUsuario.de(decoderCompleto.decode(token)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Emisor y fechas (con 60 s de tolerancia de reloj), exp y sub obligatorios y un rol aceptado. */
    static OAuth2TokenValidator<Jwt> validador(Set<Rol> rolesAceptados) {
        Set<String> nombres = rolesAceptados.stream().map(Rol::name).collect(java.util.stream.Collectors.toSet());
        OAuth2TokenValidator<Jwt> rol = jwt -> nombres.contains(jwt.getClaimAsString(CLAIM_ROL))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token",
                "El rol del token no se acepta en este servicio", null));
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(EMISOR),
                new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, s -> s != null && !s.isBlank()),
                rol);
    }

    private String construir(String username, String rol, String codigoEstudiante, long minutos) {
        Instant ahora = reloj.instant().truncatedTo(ChronoUnit.SECONDS);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(username)
                .issuedAt(ahora)
                .expiresAt(ahora.plus(minutos, ChronoUnit.MINUTES))
                .claim(CLAIM_ROL, rol);
        if (codigoEstudiante != null) {
            claims.claim(CLAIM_CODIGO, codigoEstudiante);
        }
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(cabecera, claims.build())).getTokenValue();
    }
}
