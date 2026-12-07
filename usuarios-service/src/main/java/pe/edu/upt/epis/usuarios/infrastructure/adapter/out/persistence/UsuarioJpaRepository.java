package pe.edu.upt.epis.usuarios.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {

    Optional<UsuarioEntity> findByUsername(String username);

    Optional<UsuarioEntity> findFirstByCodigoEstudiante(String codigoEstudiante);

    boolean existsByUsername(String username);

    List<UsuarioEntity> findAllByOrderByIdAsc();
}
