package pe.edu.upt.epis.ia.domain.model;

/** Respaldo determinista (escala 0-20, aprueba con 11) cuando no hay IA configurada o esta falla. */
public final class ReglasRecomendacion {

    private ReglasRecomendacion() {
    }

    public static TextoIA aplicar(SolicitudRecomendacion s) {
        String resumen = String.format("En %s obtuvo %.2f en %s; su promedio actual del curso es %.2f (%d evaluaciones).",
                s.curso(), s.nota(), s.evaluacion(), s.promedioCurso(), s.evaluacionesRegistradas());
        if (s.promedioCurso() >= 17) {
            return new TextoIA(resumen + " Desempeño sobresaliente.",
                    "Mantén tu ritmo de estudio y comparte tus estrategias con tus compañeros.",
                    "Opcional: profundiza con lecturas o proyectos avanzados del curso.");
        }
        if (s.promedioCurso() >= 14) {
            return new TextoIA(resumen + " Desempeño bueno.",
                    "Repasa los temas donde perdiste puntos y resuelve ejercicios adicionales cada semana.",
                    "Refuerza los puntos débiles con las prácticas anteriores antes de la siguiente evaluación.");
        }
        if (s.promedioCurso() >= 11) {
            return new TextoIA(resumen + " Desempeño regular: estás cerca del límite aprobatorio.",
                    "Dedica sesiones de estudio diarias y planifica el repaso de los temas evaluados.",
                    "Acude a las tutorías del docente y trabaja en grupo los temas con menor puntaje.");
        }
        return new TextoIA(resumen + " Desempeño en riesgo: el promedio está por debajo de 11.",
                "Reorganiza tu plan de estudio, prioriza los temas básicos y practica con ejercicios guiados.",
                "Solicita tutoría con el docente cuanto antes y prepara un plan de recuperación para las próximas evaluaciones.");
    }
}
