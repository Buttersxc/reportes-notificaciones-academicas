package pe.edu.upt.epis.ia.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.ia.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.ia.application.port.out.GeneradorIAPort;
import pe.edu.upt.epis.ia.application.port.out.RecomendacionRepositoryPort;
import pe.edu.upt.epis.ia.application.service.RecomendacionService;

@Configuration
class IaBeanConfig {

    @Bean
    RecomendacionService recomendacionService(GeneradorIAPort ia, @Value("${app.ia.proveedor}") String proveedor,
                                              RecomendacionRepositoryPort repositorio, AuditoriaPort auditoria) {
        return new RecomendacionService(ia, proveedor.toUpperCase(), repositorio, auditoria);
    }

    @Bean
    AuditoriaClient auditoriaClient(@Value("${app.clients.auditoria-url}") String url, JwtService jwt,
                                    @Value("${spring.application.name}") String nombre) {
        return new AuditoriaClient(url, jwt, nombre);
    }
}
