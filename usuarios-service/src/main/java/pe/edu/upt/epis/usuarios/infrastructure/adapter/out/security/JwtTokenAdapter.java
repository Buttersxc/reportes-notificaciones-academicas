package pe.edu.upt.epis.usuarios.infrastructure.adapter.out.security;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.usuarios.application.port.out.TokenPort;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

@Component
class JwtTokenAdapter implements TokenPort {

    private final JwtService jwtService;

    JwtTokenAdapter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public String generar(Usuario usuario) {
        return jwtService.generar(usuario.username(), usuario.rol().name(), usuario.codigoEstudiante());
    }
}
