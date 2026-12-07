package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.notificaciones.application.port.out.AuditoriaPort;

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
