package pe.edu.upt.epis.notificaciones.application.service;

import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.ConsultarHistorialUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.NotificarNotaUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.VincularTelegramUseCase;
import pe.edu.upt.epis.notificaciones.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.CodigoVinculacionRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.notificaciones.application.port.out.HistorialRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.IaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;
import pe.edu.upt.epis.notificaciones.application.port.out.VinculoRepositoryPort;
import pe.edu.upt.epis.notificaciones.domain.model.CodigoVinculacion;
import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.InstruccionesVinculo;
import pe.edu.upt.epis.notificaciones.domain.model.MensajeNota;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.notificaciones.domain.model.RecomendacionIA;
import pe.edu.upt.epis.notificaciones.domain.model.ResumenNotificaciones;
import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NotificacionService
        implements VincularTelegramUseCase, AtenderBotUseCase, NotificarNotaUseCase, ConsultarHistorialUseCase {

    /** Vigencia del código de vínculo: suficiente para abrir Telegram, corta para que no sirva si se filtra. */
    public static final Duration VIGENCIA_CODIGO = Duration.ofMinutes(15);

    private static final Pattern CHAT_ID = Pattern.compile("-?\\d{5,20}");
    /** /start, /start CODIGO o /start@NombreBot CODIGO (así lo envía Telegram al abrir el enlace t.me). */
    private static final Pattern START = Pattern.compile("^/start(?:@\\w+)?(?:\\s+(\\S+))?\\s*$",
            Pattern.CASE_INSENSITIVE);
    /** Sin 0/O ni 1/I/L para que el código se pueda dictar o copiar sin confusiones. */
    private static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int LARGO_CODIGO = 8;
    private static final int LIMITE_MAXIMO = 500;
    private static final String SISTEMA_BOT = "bot-telegram";

    static final String AYUDA = "Hola, soy el bot de notificaciones académicas de la EPIS. Para recibir aquí tus notas, "
            + "entra a la web con tu cuenta, abre la pestaña Telegram, pulsa «Generar código» y envíame /start CÓDIGO "
            + "(o abre el enlace que te muestra).";
    static final String CODIGO_INVALIDO = "El código no es válido o ya venció. Genera uno nuevo en la web "
            + "(pestaña Telegram) y vuelve a enviarlo con /start CÓDIGO.";

    private final VinculoRepositoryPort vinculos;
    private final CodigoVinculacionRepositoryPort codigos;
    private final HistorialRepositoryPort historial;
    private final TelegramPort telegram;
    private final IaPort ia;
    private final AuditoriaPort auditoria;
    private final EstudiantesPort estudiantes;
    private final Clock reloj;
    private final SecureRandom azar = new SecureRandom();

    public NotificacionService(VinculoRepositoryPort vinculos, CodigoVinculacionRepositoryPort codigos,
                               HistorialRepositoryPort historial, TelegramPort telegram, IaPort ia,
                               AuditoriaPort auditoria, EstudiantesPort estudiantes, Clock reloj) {
        this.vinculos = vinculos;
        this.codigos = codigos;
        this.historial = historial;
        this.telegram = telegram;
        this.ia = ia;
        this.auditoria = auditoria;
        this.estudiantes = estudiantes;
        this.reloj = reloj;
    }

    // ---- Vínculo con Telegram ----

    @Override
    public VinculoTelegram vincular(String codigoEstudiante, String chatId, String usuario) {
        validarChatId(chatId);
        exigirEstudiante(codigoEstudiante);
        return guardarVinculo(codigoEstudiante, chatId, usuario, "estudiante=" + codigoEstudiante + " (manual)");
    }

    @Override
    public InstruccionesVinculo generarCodigo(String codigoEstudiante, String usuario) {
        exigirEstudiante(codigoEstudiante);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        codigos.eliminarVencidos(ahora);
        CodigoVinculacion codigo = codigos.guardar(
                new CodigoVinculacion(codigoNuevo(), codigoEstudiante, ahora.plus(VIGENCIA_CODIGO)));
        auditoria.registrar("TELEGRAM_CODIGO_GENERADO", usuario, "estudiante=" + codigoEstudiante);
        String bot = telegram.nombreBot().orElse(null);
        String enlace = bot == null ? null : "https://t.me/" + bot + "?start=" + codigo.codigo();
        return new InstruccionesVinculo(codigo.codigo(), codigo.expira(), telegram.simulado(), bot, enlace);
    }

    @Override
    public List<VinculoTelegram> listar() {
        return vinculos.listar();
    }

    @Override
    public VinculoTelegram buscar(String codigoEstudiante) {
        return vinculos.buscarPorCodigo(codigoEstudiante).orElseThrow(() ->
                new RecursoNoEncontradoException("El estudiante " + codigoEstudiante + " no tiene Telegram vinculado"));
    }

    @Override
    public VinculoTelegram cambiarEstado(String codigoEstudiante, boolean activo, String usuario) {
        VinculoTelegram actual = buscar(codigoEstudiante);
        VinculoTelegram guardado = vinculos.guardar(actual.conActivo(activo));
        auditoria.registrar(activo ? "TELEGRAM_ACTIVADO" : "TELEGRAM_DESACTIVADO", usuario,
                "estudiante=" + codigoEstudiante);
        return guardado;
    }

    private void validarChatId(String chatId) {
        if (chatId == null || !CHAT_ID.matcher(chatId).matches()) {
            throw new ReglaNegocioException("El chatId de Telegram debe ser numérico");
        }
    }

    private void exigirEstudiante(String codigoEstudiante) {
        if (!estudiantes.existeEstudiante(codigoEstudiante)) {
            throw new ReglaNegocioException("No hay un estudiante registrado con el código " + codigoEstudiante);
        }
    }

    /** Crea o reemplaza el vínculo del estudiante; queda activo aunque el anterior estuviera pausado. */
    private VinculoTelegram guardarVinculo(String codigoEstudiante, String chatId, String usuario, String detalle) {
        Long id = vinculos.buscarPorCodigo(codigoEstudiante).map(VinculoTelegram::id).orElse(null);
        VinculoTelegram guardado = vinculos.guardar(
                new VinculoTelegram(id, codigoEstudiante, chatId, true, LocalDateTime.now(reloj)));
        auditoria.registrar("TELEGRAM_VINCULADO", usuario, detalle);
        return guardado;
    }

    private String codigoNuevo() {
        String codigo;
        do {
            StringBuilder sb = new StringBuilder(LARGO_CODIGO);
            for (int i = 0; i < LARGO_CODIGO; i++) {
                sb.append(ALFABETO.charAt(azar.nextInt(ALFABETO.length())));
            }
            codigo = sb.toString();
        } while (codigos.buscar(codigo).isPresent());
        return codigo;
    }

    // ---- Bot de Telegram ----

    @Override
    public String atender(String chatId, String texto) {
        String respuesta = responder(chatId, texto);
        try {
            telegram.enviar(chatId, respuesta);
        } catch (RuntimeException e) {
            // el vínculo (si lo hubo) ya quedó guardado: no responder en el chat no lo deshace
        }
        return respuesta;
    }

    @Override
    public String simular(String chatId, String texto) {
        if (!telegram.simulado()) {
            throw new ReglaNegocioException("Hay un bot de Telegram real configurado: escríbele desde Telegram");
        }
        validarChatId(chatId);
        return atender(chatId, texto);
    }

    private String responder(String chatId, String texto) {
        Matcher m = START.matcher(texto == null ? "" : texto.trim());
        if (!m.matches() || m.group(1) == null || !CHAT_ID.matcher(chatId).matches()) {
            return AYUDA;
        }
        String valor = m.group(1).toUpperCase(Locale.ROOT);
        Optional<CodigoVinculacion> encontrado = codigos.buscar(valor);
        if (encontrado.isEmpty()) {
            return CODIGO_INVALIDO;
        }
        CodigoVinculacion codigo = encontrado.get();
        codigos.eliminar(codigo.codigo()); // un solo uso, también si ya venció
        if (codigo.vencido(LocalDateTime.now(reloj))) {
            return CODIGO_INVALIDO;
        }
        guardarVinculo(codigo.codigoEstudiante(), chatId, SISTEMA_BOT,
                "estudiante=" + codigo.codigoEstudiante() + " (/start en Telegram)");
        return "¡Listo! Este chat quedó vinculado al estudiante " + codigo.codigoEstudiante()
                + ". Aquí recibirás tus notas y recomendaciones de estudio.";
    }

    // ---- Notificación de notas ----

    @Override
    public HistorialEnvio notificar(NotaPublicadaEvento e, String usuario) {
        Optional<VinculoTelegram> vinculo = vinculos.buscarPorCodigo(e.codigoEstudiante());
        if (vinculo.isEmpty()) {
            return registrar(e, "", EstadoEnvio.SIN_VINCULO, "El estudiante no tiene Telegram vinculado", usuario);
        }
        if (!vinculo.get().activo()) {
            return registrar(e, "", EstadoEnvio.SIN_VINCULO, "El vínculo de Telegram está desactivado", usuario);
        }
        RecomendacionIA recomendacion = ia.recomendar(e).orElse(null);
        String mensaje = MensajeNota.componer(e, recomendacion);
        try {
            EstadoEnvio estado = telegram.enviar(vinculo.get().chatId(), mensaje);
            return registrar(e, mensaje, estado, recomendacion == null ? "Sin recomendación de IA" : "Con recomendación de IA", usuario);
        } catch (RuntimeException ex) {
            return registrar(e, mensaje, EstadoEnvio.FALLIDO, ex.getMessage(), usuario);
        }
    }

    private HistorialEnvio registrar(NotaPublicadaEvento e, String mensaje, EstadoEnvio estado, String detalle,
                                     String usuario) {
        String detalleFinal = e.correccion() ? "Corrección de nota. " + detalle : detalle;
        HistorialEnvio guardado = historial.guardar(new HistorialEnvio(null, e.codigoEstudiante(), e.nombreCurso(),
                e.evaluacion(), e.nota(), mensaje, estado, detalleFinal, LocalDateTime.now(reloj)));
        auditoria.registrar("NOTIFICACION_" + estado, usuario, e.codigoEstudiante() + " " + e.codigoCurso()
                + " " + e.evaluacion());
        return guardado;
    }

    @Override
    public List<HistorialEnvio> deEstudiante(String codigoEstudiante) {
        return historial.porEstudiante(codigoEstudiante);
    }

    @Override
    public List<HistorialEnvio> ultimos(int limite) {
        return historial.ultimos(Math.max(1, Math.min(limite, LIMITE_MAXIMO)));
    }

    @Override
    public ResumenNotificaciones resumen() {
        // todos los estados, también los que aún no tienen envíos
        Map<EstadoEnvio, Long> porEstado = new EnumMap<>(EstadoEnvio.class);
        for (EstadoEnvio estado : EstadoEnvio.values()) {
            porEstado.put(estado, 0L);
        }
        porEstado.putAll(historial.contarPorEstado());
        long envios = porEstado.values().stream().mapToLong(Long::longValue).sum();
        return new ResumenNotificaciones(vinculos.contar(), vinculos.contarActivos(), envios, porEstado);
    }
}
