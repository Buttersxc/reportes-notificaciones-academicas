package pe.edu.upt.epis.auditoria.application.port.out;

import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AuditoriaRepositoryPort {

    RegistroAuditoria guardar(RegistroAuditoria registro);

    List<RegistroAuditoria> buscar(String servicio, String usuario, String accion, int limite);

    long contar();

    long contarDesde(LocalDateTime desde);

    Map<String, Long> contarPorServicio();
}
