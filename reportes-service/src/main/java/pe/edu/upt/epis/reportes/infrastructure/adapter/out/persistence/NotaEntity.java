package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Una nota por estudiante y evaluación (uk_nota_estudiante_evaluacion). evaluacion_id admite null solo para
 * notas antiguas, anteriores a las evaluaciones; MySQL permite varios null en una restricción única.
 */
@Entity
@Table(name = "notas",
        uniqueConstraints = @UniqueConstraint(name = "uk_nota_estudiante_evaluacion",
                columnNames = {"codigo_estudiante", "evaluacion_id"}),
        indexes = {
                @Index(name = "idx_notas_estudiante", columnList = "codigo_estudiante"),
                @Index(name = "idx_notas_seccion", columnList = "seccion_id"),
                @Index(name = "idx_notas_evaluacion", columnList = "evaluacion_id")})
class NotaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "codigo_estudiante", nullable = false, length = 20)
    String codigoEstudiante;

    @Column(name = "nombre_estudiante", nullable = false, length = 200)
    String nombreEstudiante;

    @Column(name = "matricula_id", nullable = false)
    Long matriculaId;

    @Column(name = "seccion_id", nullable = false)
    Long seccionId;

    @Column(name = "codigo_curso", nullable = false, length = 20)
    String codigoCurso;

    @Column(name = "nombre_curso", nullable = false, length = 150)
    String nombreCurso;

    @Column(name = "codigo_seccion", nullable = false, length = 10)
    String codigoSeccion;

    @Column(nullable = false, length = 10)
    String periodo;

    @Column(name = "evaluacion_id")
    Long evaluacionId;

    /** Nombre de la evaluación al publicar la nota. */
    @Column(nullable = false, length = 100)
    String evaluacion;

    @Column(nullable = false)
    double valor;

    @Column(nullable = false)
    LocalDateTime fecha;

    @Column(name = "publicado_por", nullable = false, length = 50)
    String publicadoPor;

    @Column(name = "fecha_correccion")
    LocalDateTime fechaCorreccion;

    @Column(name = "corregido_por", length = 50)
    String corregidoPor;
}
