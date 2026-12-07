package pe.edu.upt.epis.usuarios.application.port.out;

/** Registro de trazabilidad en el MS Auditoría e Historial (no debe romper el flujo si falla). */
public interface AuditoriaPort {

    void registrar(String accion, String usuario, String detalle);
}
