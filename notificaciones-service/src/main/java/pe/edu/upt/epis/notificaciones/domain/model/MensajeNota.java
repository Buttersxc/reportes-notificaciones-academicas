package pe.edu.upt.epis.notificaciones.domain.model;

/** Redacta el texto que recibe el estudiante: nota, curso, sección, evaluación y recomendación. */
public final class MensajeNota {

    private MensajeNota() {
    }

    public static String componer(NotaPublicadaEvento e, RecomendacionIA r) {
        StringBuilder sb = new StringBuilder()
                .append(e.correccion() ? "✏️ Nota corregida\n" : "📚 Nueva nota publicada\n")
                .append("Estudiante: ").append(e.nombreEstudiante()).append('\n')
                .append("Curso: ").append(e.nombreCurso()).append(" (").append(e.codigoCurso()).append(")\n")
                .append("Sección: ").append(e.seccion()).append(" - ").append(e.periodo()).append('\n')
                .append("Evaluación: ").append(e.evaluacion()).append('\n')
                .append(String.format("Nota: %.2f / 20%n", e.nota()))
                .append(String.format("Promedio ponderado del curso: %.2f%n", e.promedioCurso()));
        if (r != null) {
            sb.append("\n🧠 Resumen: ").append(r.resumenDesempeno())
                    .append("\n📖 Recomendación: ").append(r.recomendacionEstudio())
                    .append("\n🔧 Refuerzo: ").append(r.sugerenciaRefuerzo());
        }
        return sb.toString();
    }
}
