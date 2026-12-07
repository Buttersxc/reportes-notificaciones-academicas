package pe.edu.upt.epis.auditoria.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.auditoria.application.port.out.AuditoriaRepositoryPort;
import pe.edu.upt.epis.auditoria.application.service.AuditoriaService;

@Configuration
class AuditoriaBeanConfig {

    @Bean
    AuditoriaService auditoriaService(AuditoriaRepositoryPort repositorio) {
        return new AuditoriaService(repositorio);
    }
}
