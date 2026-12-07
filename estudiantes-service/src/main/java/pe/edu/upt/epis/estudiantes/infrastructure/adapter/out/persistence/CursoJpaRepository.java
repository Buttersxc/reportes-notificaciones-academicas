package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface CursoJpaRepository extends JpaRepository<CursoEntity, Long> {

    boolean existsByCodigo(String codigo);
}
