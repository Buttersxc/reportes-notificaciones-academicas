package pe.edu.upt.epis.common.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.common.security.JwtService;

import java.util.Map;

/**
 * Cliente del MS Auditoría e Historial (paso 6 del flujo: registro del historial y trazabilidad).
 * Un fallo de auditoría se registra en el log pero nunca interrumpe la operación de negocio.
 */
public class AuditoriaClient {

    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaClient.class);

    private final RestClient cliente;
    private final String servicio;

    public AuditoriaClient(String baseUrl, JwtService jwt, String servicio) {
        this.cliente = ClienteHttp.crear(baseUrl, jwt, servicio, 3);
        this.servicio = servicio;
    }

    public void registrar(String accion, String usuario, String detalle) {
        try {
            cliente.post().uri("/api/auditoria")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("servicio", servicio,
                            "accion", accion,
                            "usuario", usuario == null ? "-" : usuario,
                            "detalle", detalle == null ? "" : detalle))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            LOG.warn("No se pudo registrar auditoría '{}': {}", accion, e.getMessage());
        }
    }
}
