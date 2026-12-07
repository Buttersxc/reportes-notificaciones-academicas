package pe.edu.upt.epis.estudiantes.application.port.out;

public interface AuditoriaPort {

    void registrar(String accion, String usuario, String detalle);
}
