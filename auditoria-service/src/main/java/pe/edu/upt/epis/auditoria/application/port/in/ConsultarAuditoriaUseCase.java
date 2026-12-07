package pe.edu.upt.epis.auditoria.application.port.in;

import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;
import pe.edu.upt.epis.auditoria.domain.model.ResumenAuditoria;

import java.util.List;

public interface ConsultarAuditoriaUseCase {

    /** Los filtros nulos se ignoran; devuelve primero lo más reciente. */
    List<RegistroAuditoria> consultar(String servicio, String usuario, String accion, int limite);

    /** Totales para el panel del administrador. */
    ResumenAuditoria resumen();
}
