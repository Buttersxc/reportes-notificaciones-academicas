package pe.edu.upt.epis.estudiantes.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.common.client.ClienteHttp;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.estudiantes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.estudiantes.application.port.out.EstudianteRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.MatriculaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.OfertaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.UsuariosPort;
import pe.edu.upt.epis.estudiantes.application.service.AcademicoService;
import pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.client.UsuariosRestAdapter;

/** Ensambla el núcleo de aplicación (puro) con sus adaptadores. */
@Configuration
class EstudiantesBeanConfig {

    @Bean
    AcademicoService academicoService(EstudianteRepositoryPort estudiantes, OfertaRepositoryPort oferta,
                                      MatriculaRepositoryPort matriculas, AuditoriaPort auditoria,
                                      UsuariosPort usuarios) {
        return new AcademicoService(estudiantes, oferta, matriculas, auditoria, usuarios);
    }

    @Bean
    UsuariosPort usuariosPort(@Value("${app.clients.usuarios-url}") String url, JwtService jwt,
                              @Value("${spring.application.name}") String nombre) {
        return new UsuariosRestAdapter(ClienteHttp.crear(url, jwt, nombre, 5));
    }

    @Bean
    AuditoriaClient auditoriaClient(@Value("${app.clients.auditoria-url}") String url, JwtService jwt,
                                    @Value("${spring.application.name}") String nombre) {
        return new AuditoriaClient(url, jwt, nombre);
    }
}
