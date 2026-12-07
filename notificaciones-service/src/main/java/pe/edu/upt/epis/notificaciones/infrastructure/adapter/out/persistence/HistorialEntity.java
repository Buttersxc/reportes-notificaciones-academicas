package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;

import java.time.LocalDateTime;

@Entity
@Table(name = "historial_envios", indexes = @Index(name = "idx_historial_estudiante", columnList = "codigo_estudiante"))
class HistorialEntity {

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

    @Column(length = 4000)
    String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    EstadoEnvio estado;

    @Column(length = 500)
    String detalle;

    @Column(nullable = false)
    LocalDateTime fecha;
}
