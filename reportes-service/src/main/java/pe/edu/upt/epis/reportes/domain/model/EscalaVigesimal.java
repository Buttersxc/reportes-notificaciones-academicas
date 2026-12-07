package pe.edu.upt.epis.reportes.domain.model;

/** Escala de calificación 0 a 20; se aprueba con 11. */
public final class EscalaVigesimal {

    public static final double MINIMA = 0;
    public static final double MAXIMA = 20;
    public static final double APROBATORIA = 11;

    private EscalaVigesimal() {
    }

    public static boolean esValida(double valor) {
        return valor >= MINIMA && valor <= MAXIMA;
    }

    public static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
