package pe.edu.upt.epis.reportes.infrastructure.adapter.out.client;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.domain.model.MatriculaInfo;
import pe.edu.upt.epis.reportes.domain.model.SeccionInfo;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

class EstudiantesRestAdapter implements EstudiantesPort {

    private static final String NO_DISPONIBLE = "El MS Estudiantes y Matrícula no está disponible";

    private final RestClient cliente;

    EstudiantesRestAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public Optional<MatriculaInfo> buscarMatricula(String codigoEstudiante, Long seccionId) {
        return matriculasDe(codigoEstudiante).stream().filter(m -> seccionId.equals(m.seccionId())).findFirst();
    }

    @Override
    public List<MatriculaInfo> matriculasDe(String codigoEstudiante) {
        try {
            MatriculaInfo[] matriculas = cliente.get()
                    .uri("/api/estudiantes/{codigo}/matriculas", codigoEstudiante)
                    .retrieve().body(MatriculaInfo[].class);
            return matriculas == null ? List.of() : Arrays.asList(matriculas);
        } catch (HttpClientErrorException.NotFound e) {
            return List.of();
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(NO_DISPONIBLE, e);
        }
    }

    @Override
    public Optional<SeccionInfo> buscarSeccion(Long seccionId) {
        try {
            return Optional.ofNullable(cliente.get().uri("/api/secciones/{id}", seccionId)
                    .retrieve().body(SeccionInfo.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(NO_DISPONIBLE, e);
        }
    }
}
