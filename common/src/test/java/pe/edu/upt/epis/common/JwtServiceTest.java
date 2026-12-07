package pe.edu.upt.epis.common;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.common.security.JwtUsuarioAuthentication;
import pe.edu.upt.epis.common.security.Rol;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "clave-de-pruebas-con-al-menos-32-bytes!!";
    private final JwtService jwt = new JwtService(SECRET, 5);

    /** Firma un token con la clave correcta pero con los claims que se quieran probar. */
    private static String firmar(JwtClaimsSet claims) {
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @Test
    void generaYValidaTokenConClaimsEstandar() {
        String token = jwt.generar("ana", Rol.ESTUDIANTE.name(), "2021-001");
        var usuario = jwt.validar(token).orElseThrow();
        assertEquals("ana", usuario.username());
        assertEquals("ESTUDIANTE", usuario.rol());
        assertEquals("2021-001", usuario.codigoEstudiante());

        var decodificado = jwt.decodificador(EnumSet.allOf(Rol.class)).decode(token);
        assertEquals(JwtService.EMISOR, decodificado.getClaimAsString("iss"));
        assertEquals(5 * 60, decodificado.getExpiresAt().getEpochSecond() - decodificado.getIssuedAt().getEpochSecond());
    }

    @Test
    void rechazaTokenManipuladoOFirmadoConOtraClave() {
        String ajeno = new JwtService("otra-clave-distinta-de-32-bytes-o-mas!!", 5).generar("x", "ADMINISTRADOR", null);
        assertTrue(jwt.validar(ajeno).isEmpty());
        assertTrue(jwt.validar("no-es-un-jwt").isEmpty());
        String propio = jwt.generar("ana", "ESTUDIANTE", "2021-001");
        String[] partes = propio.split("\\.");
        String cambiado = partes[0] + "." + partes[1].substring(0, partes[1].length() - 2) + "xx." + partes[2];
        assertTrue(jwt.validar(cambiado).isEmpty());
    }

    @Test
    void rechazaTokenVencido() {
        // emitido hace 10 minutos con 5 de vigencia
        String vencido = new JwtService(SECRET, 5, java.time.Clock.offset(java.time.Clock.systemUTC(), java.time.Duration.ofMinutes(-10))).generar("ana", "ESTUDIANTE", "2021-001");
        assertTrue(jwt.validar(vencido).isEmpty());
    }

    @Test
    void rechazaOtroEmisorRolDesconocidoOSinVencimiento() {
        Instant ahora = Instant.now();
        assertTrue(jwt.validar(firmar(JwtClaimsSet.builder().issuer("otro-sistema").subject("ana")
                .issuedAt(ahora).expiresAt(ahora.plusSeconds(300)).claim("rol", "ADMINISTRADOR").build())).isEmpty());
        assertTrue(jwt.validar(firmar(JwtClaimsSet.builder().issuer(JwtService.EMISOR).subject("ana")
                .issuedAt(ahora).expiresAt(ahora.plusSeconds(300)).claim("rol", "ROOT").build())).isEmpty());
        assertTrue(jwt.validar(firmar(JwtClaimsSet.builder().issuer(JwtService.EMISOR).subject("ana")
                .issuedAt(ahora).claim("rol", "ADMINISTRADOR").build())).isEmpty());
    }

    @Test
    void cadaServicioEligeLosRolesQueAcepta() {
        String servicio = jwt.tokenServicio("reportes-service");
        assertEquals("SERVICIO", jwt.validar(servicio).orElseThrow().rol());
        // el gateway no acepta tokens internos desde fuera
        var externo = jwt.decodificador(EnumSet.of(Rol.ESTUDIANTE, Rol.DOCENTE, Rol.ADMINISTRADOR));
        assertThrows(JwtValidationException.class, () -> externo.decode(servicio));
    }

    @Test
    void laAutenticacionExponeAlUsuarioYSuRol() {
        var token = jwt.decodificador(EnumSet.allOf(Rol.class)).decode(jwt.generar("doc", "DOCENTE", null));
        var auth = new JwtUsuarioAuthentication(token);
        assertTrue(auth.isAuthenticated());
        assertEquals("doc", auth.getName());
        assertEquals("ROLE_DOCENTE", auth.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void exigeUnaClaveDeAlMenos32Bytes() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("corta", 5));
    }
}
