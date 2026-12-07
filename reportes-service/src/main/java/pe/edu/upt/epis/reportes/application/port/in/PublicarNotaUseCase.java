package pe.edu.upt.epis.reportes.application.port.in;

import pe.edu.upt.epis.reportes.domain.model.Nota;

public interface PublicarNotaUseCase {

    /** Paso 1 del flujo: registra la nota de un estudiante en una evaluación de su sección y lo notifica. */
    Nota publicar(PublicarNotaComando comando);

    /** Cambia el valor de una nota ya publicada (con motivo), queda auditado y se vuelve a notificar. */
    Nota corregir(CorregirNotaComando comando);

    record PublicarNotaComando(String codigoEstudiante, Long evaluacionId, double valor,
                               String usuario, boolean administrador) {
    }

    record CorregirNotaComando(Long notaId, double valor, String motivo, String usuario, boolean administrador) {
    }
}
