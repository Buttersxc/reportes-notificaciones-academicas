package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "secciones")
class SeccionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "curso_id", nullable = false)
    Long cursoId;

    @Column(nullable = false, length = 10)
    String codigo;

    @Column(nullable = false, length = 10)
    String periodo;

    @Column(length = 50)
    String docente;
}
