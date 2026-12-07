package pe.edu.upt.epis.usuarios.application.port.out;

import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepositoryPort {

    Usuario guardar(Usuario usuario);

    Optional<Usuario> buscarPorId(Long id);

    Optional<Usuario> buscarPorUsername(String username);

    Optional<Usuario> buscarPorCodigoEstudiante(String codigoEstudiante);

    boolean existePorUsername(String username);

    /** Ordenados por id. */
    List<Usuario> listar();

    void eliminar(Long id);
}
