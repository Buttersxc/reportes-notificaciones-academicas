package pe.edu.upt.epis.notificaciones.application.port.in;

import pe.edu.upt.epis.notificaciones.domain.model.InstruccionesVinculo;
import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.util.List;

public interface VincularTelegramUseCase {

    /**
     * Vínculo manual (soporte del administrador) con un chatId conocido. El estudiante debe estar registrado en el
     * MS Estudiantes. Volver a vincular reactiva el vínculo.
     */
    VinculoTelegram vincular(String codigoEstudiante, String chatId, String usuario);

    /**
     * Paso 1 del vínculo por el bot: código de un solo uso, válido 15 minutos, que el estudiante envía con
     * /start CODIGO. Generar otro invalida el anterior.
     */
    InstruccionesVinculo generarCodigo(String codigoEstudiante, String usuario);

    List<VinculoTelegram> listar();

    VinculoTelegram buscar(String codigoEstudiante);

    /** Un vínculo desactivado se conserva, pero no recibe notificaciones hasta reactivarlo. */
    VinculoTelegram cambiarEstado(String codigoEstudiante, boolean activo, String usuario);
}
