package pe.edu.upt.epis.reportes.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.reportes.application.service.MigracionNotasHistoricas;

/** Al arrancar, enlaza a evaluaciones las notas antiguas que solo tenían el nombre (no hace nada si no hay). */
@Component
class MigracionNotasRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(MigracionNotasRunner.class);

    private final MigracionNotasHistoricas migracion;

    MigracionNotasRunner(MigracionNotasHistoricas migracion) {
        this.migracion = migracion;
    }

    @Override
    public void run(ApplicationArguments args) {
        var r = migracion.ejecutar();
        if (r.notasEnlazadas() + r.notasSinEnlazar() > 0) {
            LOG.info("Migración de notas antiguas: {} evaluaciones creadas, {} notas enlazadas, {} sin enlazar",
                    r.evaluacionesCreadas(), r.notasEnlazadas(), r.notasSinEnlazar());
        }
    }
}
