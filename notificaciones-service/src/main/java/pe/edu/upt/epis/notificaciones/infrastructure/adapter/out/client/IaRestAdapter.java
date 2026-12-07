package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.notificaciones.application.port.out.IaPort;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.notificaciones.domain.model.RecomendacionIA;

import java.util.Map;
import java.util.Optional;

class IaRestAdapter implements IaPort {

    private static final Logger LOG = LoggerFactory.getLogger(IaRestAdapter.class);

    private final RestClient cliente;

    IaRestAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public Optional<RecomendacionIA> recomendar(NotaPublicadaEvento e) {
        try {
            return Optional.ofNullable(cliente.post().uri("/api/ia/recomendacion")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("codigoEstudiante", e.codigoEstudiante(), "curso", e.nombreCurso(),
                            "evaluacion", e.evaluacion(), "nota", e.nota(), "promedioCurso", e.promedioCurso(),
                            "evaluacionesRegistradas", e.evaluacionesRegistradas()))
                    .retrieve().body(RecomendacionIA.class));
        } catch (RestClientException ex) {
            LOG.warn("MS IA Académica no disponible, se notifica sin recomendación: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
