package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface EvaluacionJpaRepository extends JpaRepository<EvaluacionEntity, Long> {

    List<EvaluacionEntity> findBySeccionIdOrderByIdAsc(Long seccionId);
}
