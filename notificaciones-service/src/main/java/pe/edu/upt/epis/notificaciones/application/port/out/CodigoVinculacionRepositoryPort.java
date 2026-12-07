package pe.edu.upt.epis.notificaciones.application.port.out;

import pe.edu.upt.epis.notificaciones.domain.model.CodigoVinculacion;

import java.time.LocalDateTime;
import java.util.Optional;

public interface CodigoVinculacionRepositoryPort {

    /** Guarda el código y descarta el que tuviera antes el mismo estudiante (solo vale el último). */
    CodigoVinculacion guardar(CodigoVinculacion codigo);

    Optional<CodigoVinculacion> buscar(String codigo);

    void eliminar(String codigo);

    void eliminarVencidos(LocalDateTime ahora);
}
