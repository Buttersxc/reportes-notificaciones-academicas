package pe.edu.upt.epis.usuarios.application.port.in;

import pe.edu.upt.epis.usuarios.domain.model.Usuario;

public interface AutenticarUseCase {

    ResultadoLogin login(String username, String password);

    record ResultadoLogin(String token, Usuario usuario) {
    }
}
