package pe.edu.upt.epis.auditoria.application.port.in;

import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;

public interface RegistrarAuditoriaUseCase {

    RegistroAuditoria registrar(String servicio, String accion, String usuario, String detalle);
}
