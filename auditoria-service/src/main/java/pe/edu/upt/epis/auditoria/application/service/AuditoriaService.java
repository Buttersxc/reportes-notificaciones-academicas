package pe.edu.upt.epis.auditoria.application.service;

import pe.edu.upt.epis.auditoria.application.port.in.ConsultarAuditoriaUseCase;
import pe.edu.upt.epis.auditoria.application.port.in.RegistrarAuditoriaUseCase;
import pe.edu.upt.epis.auditoria.application.port.out.AuditoriaRepositoryPort;
import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;
import pe.edu.upt.epis.auditoria.domain.model.ResumenAuditoria;

import java.time.LocalDateTime;
import java.util.List;

public class AuditoriaService implements RegistrarAuditoriaUseCase, ConsultarAuditoriaUseCase {

    private static final int LIMITE_MAXIMO = 500;
    private static final int DETALLE_MAXIMO = 500;

    private final AuditoriaRepositoryPort repositorio;

    public AuditoriaService(AuditoriaRepositoryPort repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public RegistroAuditoria registrar(String servicio, String accion, String usuario, String detalle) {
        String detalleAcotado = detalle == null ? "" : detalle.substring(0, Math.min(detalle.length(), DETALLE_MAXIMO));
        return repositorio.guardar(new RegistroAuditoria(null, servicio, accion, usuario, detalleAcotado,
                LocalDateTime.now()));
    }

    @Override
    public List<RegistroAuditoria> consultar(String servicio, String usuario, String accion, int limite) {
        int acotado = Math.max(1, Math.min(limite, LIMITE_MAXIMO));
        return repositorio.buscar(servicio, usuario, accion, acotado);
    }

    @Override
    public ResumenAuditoria resumen() {
        return new ResumenAuditoria(repositorio.contar(), repositorio.contarDesde(LocalDateTime.now().minusHours(24)),
                repositorio.contarPorServicio());
    }
}
