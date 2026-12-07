package pe.edu.upt.epis.notificaciones.application.port.in;

/** Mensajes que los estudiantes escriben al bot de Telegram (/start CODIGO vincula el chat). */
public interface AtenderBotUseCase {

    /** Procesa el texto recibido en un chat privado, responde en ese mismo chat y devuelve la respuesta. */
    String atender(String chatId, String texto);

    /** Solo sin bot real (modo simulado): procesa el mensaje como si se hubiera escrito al bot. */
    String simular(String chatId, String texto);
}
