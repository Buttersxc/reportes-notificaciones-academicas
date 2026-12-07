package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.client;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.estudiantes.application.port.out.UsuariosPort;
import pe.edu.upt.epis.estudiantes.domain.model.CuentaUsuario;

import java.util.Optional;

/** Llama al MS Usuarios con token de servicio: 404 significa que el usuario no existe. */
public class UsuariosRestAdapter implements UsuariosPort {

    private final RestClient cliente;

    public UsuariosRestAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public Optional<CuentaUsuario> buscar(String username) {
        try {
            return Optional.ofNullable(cliente.get().uri("/api/usuarios/username/{username}", username)
                    .retrieve().body(CuentaUsuario.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(
                    "El MS Usuarios no está disponible para validar al docente", e);
        }
    }
}
