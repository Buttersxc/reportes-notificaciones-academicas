package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "evaluaciones",
        uniqueConstraints = @UniqueConstraint(name = "uk_evaluacion_seccion_nombre", columnNames = {"seccion_id", "nombre"}),
        indexes = @Index(name = "idx_evaluaciones_seccion", columnList = "seccion_id"))
class EvaluacionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "seccion_id", nullable = false)
    Long seccionId;

    @Column(nullable = false, length = 100)
    String nombre;

    /** Porcentaje del promedio del curso (mayor que 0, máximo 100). */
    @Column(nullable = false)
    double peso;

    LocalDate fecha;

    @Column(name = "creada_por", nullable = false, length = 50)
    String creadaPor;
}
