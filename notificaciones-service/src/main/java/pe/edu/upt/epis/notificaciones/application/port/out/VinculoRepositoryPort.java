package pe.edu.upt.epis.notificaciones.application.port.out;

import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.util.List;
import java.util.Optional;

public interface VinculoRepositoryPort {

    VinculoTelegram guardar(VinculoTelegram vinculo);

    Optional<VinculoTelegram> buscarPorCodigo(String codigoEstudiante);

    List<VinculoTelegram> listar();

    long contar();

    long contarActivos();
}
