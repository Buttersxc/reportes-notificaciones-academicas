package pe.edu.upt.epis.common.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken;

import java.util.List;
import java.util.Map;

/**
 * Autenticación de un JWT ya validado por el Resource Server. El principal es {@link JwtUsuario}, así los controladores
 * usan {@code @AuthenticationPrincipal JwtUsuario} y las reglas {@code authentication.principal.codigoEstudiante()}.
 */
public class JwtUsuarioAuthentication extends AbstractOAuth2TokenAuthenticationToken<Jwt> {

    public JwtUsuarioAuthentication(Jwt jwt) {
        this(jwt, JwtUsuario.de(jwt));
    }

    private JwtUsuarioAuthentication(Jwt jwt, JwtUsuario usuario) {
        super(jwt, usuario, jwt, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol())));
        setAuthenticated(true);
    }

    @Override
    public Map<String, Object> getTokenAttributes() {
        return getToken().getClaims();
    }

    @Override
    public String getName() {
        return ((JwtUsuario) getPrincipal()).username();
    }
}
