package pe.edu.upt.epis.estudiantes.infrastructure.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.estudiantes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.estudiantes.application.port.out.EstudianteRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.MatriculaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.OfertaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.service.AcademicoService;
import pe.edu.upt.epis.estudiantes.domain.model.CuentaUsuario;

import java.util.Optional;

/**
 * Datos de demostración: un estudiante matriculado en una sección (coincide con el usuario 'estudiante').
 * El usuario 'docente' lo crea la semilla del MS Usuarios, que puede no haber arrancado todavía: por eso aquí
 * no se consulta ese servicio. Las demás reglas (duplicados, curso existente) sí se aplican.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
class SemillaAcademica implements CommandLineRunner {

    private static final String SISTEMA = "semilla";

    private final AcademicoService academico;

    SemillaAcademica(EstudianteRepositoryPort estudiantes, OfertaRepositoryPort oferta,
                     MatriculaRepositoryPort matriculas, AuditoriaPort auditoria) {
        this.academico = new AcademicoService(estudiantes, oferta, matriculas, auditoria,
                username -> Optional.of(new CuentaUsuario(username, CuentaUsuario.DOCENTE, true)));
    }

    @Override
    public void run(String... args) {
        if (!academico.listar().isEmpty()) {
            return;
        }
        academico.registrar("2021000001", "Ana", "Torres Quispe", SISTEMA);
        var curso = academico.crearCurso("INF-101", "Ingeniería de Software", SISTEMA);
        var seccion = academico.crearSeccion(curso.id(), "A", "2026-II", "docente", SISTEMA);
        academico.matricular("2021000001", seccion.id(), SISTEMA);
    }
}
