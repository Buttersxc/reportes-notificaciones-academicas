package pe.edu.upt.epis.usuarios.application.port.out;

import pe.edu.upt.epis.usuarios.domain.model.Usuario;

public interface TokenPort {

    String generar(Usuario usuario);
}
