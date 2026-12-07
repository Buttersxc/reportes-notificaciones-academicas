package pe.edu.upt.epis.usuarios.infrastructure.adapter.out.client;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.usuarios.application.port.out.EstudiantesPort;

/** Llama al MS Estudiantes con token de servicio: 404 significa que el código no existe. */
public class EstudiantesRestAdapter implements EstudiantesPort {

    private final RestClient cliente;

    public EstudiantesRestAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public boolean existeEstudiante(String codigo) {
        try {
            cliente.get().uri("/api/estudiantes/{codigo}", codigo).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(
                    "El MS Estudiantes y Matrícula no está disponible para validar el código", e);
        }
    }
}
