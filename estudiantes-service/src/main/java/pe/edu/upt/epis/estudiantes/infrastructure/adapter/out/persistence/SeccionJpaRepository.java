package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface SeccionJpaRepository extends JpaRepository<SeccionEntity, Long> {

    List<SeccionEntity> findByCursoId(Long cursoId);
}
