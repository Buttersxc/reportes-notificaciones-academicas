package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface NotaJpaRepository extends JpaRepository<NotaEntity, Long> {

    List<NotaEntity> findByCodigoEstudianteOrderByFechaAscIdAsc(String codigoEstudiante);

    List<NotaEntity> findBySeccionIdOrderByFechaAscIdAsc(Long seccionId);

    boolean existsByCodigoEstudianteAndEvaluacionId(String codigoEstudiante, Long evaluacionId);

    long countByEvaluacionId(Long evaluacionId);

    List<NotaEntity> findByEvaluacionIdIsNullOrderByFechaDescIdDesc();

    long countByFechaCorreccionIsNotNull();

    long countByValorGreaterThanEqual(double minimo);

    @Query("select count(distinct n.codigoEstudiante) from NotaEntity n")
    long contarEstudiantes();
}
