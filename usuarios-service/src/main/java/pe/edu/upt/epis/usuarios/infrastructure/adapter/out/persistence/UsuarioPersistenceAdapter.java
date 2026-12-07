package pe.edu.upt.epis.usuarios.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.usuarios.application.port.out.UsuarioRepositoryPort;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

@Component
class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository jpa;

    UsuarioPersistenceAdapter(UsuarioJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        return aDominio(jpa.save(aEntidad(usuario)));
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return jpa.findById(id).map(UsuarioPersistenceAdapter::aDominio);
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        return jpa.findByUsername(username).map(UsuarioPersistenceAdapter::aDominio);
    }

    @Override
    public Optional<Usuario> buscarPorCodigoEstudiante(String codigoEstudiante) {
        return jpa.findFirstByCodigoEstudiante(codigoEstudiante).map(UsuarioPersistenceAdapter::aDominio);
    }

    @Override
    public boolean existePorUsername(String username) {
        return jpa.existsByUsername(username);
    }

    @Override
    public List<Usuario> listar() {
        return jpa.findAllByOrderByIdAsc().stream().map(UsuarioPersistenceAdapter::aDominio).toList();
    }

    @Override
    public void eliminar(Long id) {
        jpa.deleteById(id);
    }

    private static UsuarioEntity aEntidad(Usuario u) {
        UsuarioEntity e = new UsuarioEntity();
        e.id = u.id();
        e.username = u.username();
        e.passwordHash = u.passwordHash();
        e.rol = u.rol();
        e.codigoEstudiante = u.codigoEstudiante();
        e.activo = u.activo();
        return e;
    }

    private static Usuario aDominio(UsuarioEntity e) {
        return new Usuario(e.id, e.username, e.passwordHash, e.rol, e.codigoEstudiante, e.activo);
    }
}
