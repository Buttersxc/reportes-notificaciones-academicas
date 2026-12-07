package pe.edu.upt.epis.ia.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "recomendaciones", indexes = @Index(name = "idx_recomendaciones_estudiante", columnList = "codigo_estudiante"))
class RecomendacionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "codigo_estudiante", nullable = false, length = 20)
    String codigoEstudiante;

    @Column(nullable = false, length = 150)
    String curso;

    @Column(nullable = false, length = 100)
    String evaluacion;

    @Column(nullable = false)
    double nota;

    @Column(name = "promedio_curso", nullable = false)
    double promedioCurso;

    @Column(name = "resumen_desempeno", nullable = false, length = 1000)
    String resumenDesempeno;

    @Column(name = "recomendacion_estudio", nullable = false, length = 1000)
    String recomendacionEstudio;

    @Column(name = "sugerencia_refuerzo", nullable = false, length = 1000)
    String sugerenciaRefuerzo;

    @Column(name = "generada_por", nullable = false, length = 20)
    String generadaPor;

    @Column(nullable = false)
    LocalDateTime fecha;
}
