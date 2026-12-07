package pe.edu.upt.epis.reportes.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.reportes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;
import pe.edu.upt.epis.reportes.application.service.AutorizacionSeccion;
import pe.edu.upt.epis.reportes.application.service.EvaluacionesService;
import pe.edu.upt.epis.reportes.application.service.MigracionNotasHistoricas;
import pe.edu.upt.epis.reportes.application.service.NotasService;

/** Ensambla el núcleo de aplicación (puro) con sus adaptadores. */
@Configuration
class ReportesBeanConfig {

    @Bean
    AutorizacionSeccion autorizacionSeccion(EstudiantesPort estudiantes) {
        return new AutorizacionSeccion(estudiantes);
    }

    @Bean
    NotasService notasService(NotaRepositoryPort notas, EvaluacionRepositoryPort evaluaciones,
                              EstudiantesPort estudiantes, AutorizacionSeccion autorizacion,
                              NotificacionPort notificaciones, AuditoriaPort auditoria) {
        return new NotasService(notas, evaluaciones, estudiantes, autorizacion, notificaciones, auditoria);
    }

    @Bean
    EvaluacionesService evaluacionesService(EvaluacionRepositoryPort evaluaciones, NotaRepositoryPort notas,
                                            AutorizacionSeccion autorizacion, AuditoriaPort auditoria) {
        return new EvaluacionesService(evaluaciones, notas, autorizacion, auditoria);
    }

    @Bean
    MigracionNotasHistoricas migracionNotasHistoricas(NotaRepositoryPort notas,
                                                      EvaluacionRepositoryPort evaluaciones) {
        return new MigracionNotasHistoricas(notas, evaluaciones);
    }
}
