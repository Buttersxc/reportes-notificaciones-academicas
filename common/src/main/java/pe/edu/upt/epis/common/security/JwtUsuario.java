package pe.edu.upt.epis.common.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Datos del usuario autenticado extraídos del JWT. */
public record JwtUsuario(String username, String rol, String codigoEstudiante) {

    public static JwtUsuario de(Jwt jwt) {
        return new JwtUsuario(jwt.getSubject(), jwt.getClaimAsString(JwtService.CLAIM_ROL),
                jwt.getClaimAsString(JwtService.CLAIM_CODIGO));
    }

    public boolean esAdministrador() {
        return Rol.ADMINISTRADOR.name().equals(rol);
    }
}
