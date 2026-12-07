package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.client;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.estudiantes.application.port.out.AuditoriaPort;

@Component
class AuditoriaRestAdapter implements AuditoriaPort {

    private final AuditoriaClient cliente;

    AuditoriaRestAdapter(AuditoriaClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public void registrar(String accion, String usuario, String detalle) {
        cliente.registrar(accion, usuario, detalle);
    }
}
