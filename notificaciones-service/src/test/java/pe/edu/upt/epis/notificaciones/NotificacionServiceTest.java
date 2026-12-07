package pe.edu.upt.epis.notificaciones;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.notificaciones.application.port.out.CodigoVinculacionRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.HistorialRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;
import pe.edu.upt.epis.notificaciones.application.port.out.VinculoRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.service.NotificacionService;
import pe.edu.upt.epis.notificaciones.domain.model.CodigoVinculacion;
import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.notificaciones.domain.model.RecomendacionIA;
import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificacionServiceTest {

    private static final NotaPublicadaEvento EVENTO = new NotaPublicadaEvento("2021000001", "Ana Torres", "INF-101",
            "Ingeniería de Software", "A", "2026-II", "Examen", 16.5, 15.25, 2, false);

    private final List<VinculoTelegram> vinculos = new ArrayList<>();
    private final List<HistorialEnvio> historial = new ArrayList<>();
    private final List<String> enviados = new ArrayList<>();
    private final List<String> auditoria = new ArrayList<>();
    private boolean iaDisponible = true;
    private boolean telegramCaido;
    private boolean modoSimulado;
    private final Map<String, CodigoVinculacion> codigos = new HashMap<>();
    private Instant instante = Instant.parse("2026-12-06T15:00:00Z");
    private final Clock reloj = new Clock() {
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zona) {
            return this;
        }

        public Instant instant() {
            return instante;
        }
    };
    private NotificacionService servicio;

    @BeforeEach
    void preparar() {
        VinculoRepositoryPort vr = new VinculoRepositoryPort() {
            public VinculoTelegram guardar(VinculoTelegram v) {
                VinculoTelegram conId = new VinculoTelegram(v.id() == null ? vinculos.size() + 1L : v.id(),
                        v.codigoEstudiante(), v.chatId(), v.activo(), v.fecha());
                vinculos.removeIf(x -> x.codigoEstudiante().equals(v.codigoEstudiante()));
                vinculos.add(conId);
                return conId;
            }

            public Optional<VinculoTelegram> buscarPorCodigo(String c) {
                return vinculos.stream().filter(v -> v.codigoEstudiante().equals(c)).findFirst();
            }

            public List<VinculoTelegram> listar() {
                return vinculos;
            }

            public long contar() {
                return vinculos.size();
            }

            public long contarActivos() {
                return vinculos.stream().filter(VinculoTelegram::activo).count();
            }
        };
        HistorialRepositoryPort hr = new HistorialRepositoryPort() {
            public HistorialEnvio guardar(HistorialEnvio h) {
                historial.add(h);
                return h;
            }

            public List<HistorialEnvio> porEstudiante(String c) {
                return historial;
            }

            public List<HistorialEnvio> ultimos(int limite) {
                return historial;
            }

            public Map<EstadoEnvio, Long> contarPorEstado() {
                Map<EstadoEnvio, Long> conteo = new java.util.EnumMap<>(EstadoEnvio.class);
                historial.forEach(h -> conteo.merge(h.estado(), 1L, Long::sum));
                return conteo;
            }
        };
        CodigoVinculacionRepositoryPort cr = new CodigoVinculacionRepositoryPort() {
            public CodigoVinculacion guardar(CodigoVinculacion c) {
                codigos.values().removeIf(x -> x.codigoEstudiante().equals(c.codigoEstudiante()));
                codigos.put(c.codigo(), c);
                return c;
            }

            public Optional<CodigoVinculacion> buscar(String codigo) {
                return Optional.ofNullable(codigos.get(codigo));
            }

            public void eliminar(String codigo) {
                codigos.remove(codigo);
            }

            public void eliminarVencidos(LocalDateTime ahora) {
                codigos.values().removeIf(c -> c.vencido(ahora));
            }
        };
        TelegramPort telegram = new TelegramPort() {
            public EstadoEnvio enviar(String chat, String texto) {
                if (telegramCaido) {
                    throw new ServicioNoDisponibleException("Sin conexión con Telegram");
                }
                enviados.add(chat + "|" + texto);
                return modoSimulado ? EstadoEnvio.SIMULADO : EstadoEnvio.ENVIADO;
            }

            public boolean simulado() {
                return modoSimulado;
            }

            public Optional<String> nombreBot() {
                return modoSimulado ? Optional.empty() : Optional.of("BotEpis");
            }
        };
        servicio = new NotificacionService(vr, cr, hr, telegram,
                e -> iaDisponible ? Optional.of(new RecomendacionIA("resumen", "estudio", "refuerzo")) : Optional.empty(),
                (accion, usuario, detalle) -> auditoria.add(accion),
                // estudiantes registrados en el MS Estudiantes (falso)
                codigo -> codigo.startsWith("2021"),
                reloj);
    }

    @Test
    void estudianteSinTelegramQuedaEnHistorialComoSinVinculo() {
        var h = servicio.notificar(EVENTO, "svc");
        assertEquals(EstadoEnvio.SIN_VINCULO, h.estado());
        assertTrue(enviados.isEmpty());
        assertTrue(auditoria.contains("NOTIFICACION_SIN_VINCULO"));
    }

    @Test
    void enviaMensajeCompletoConRecomendacion() {
        servicio.vincular("2021000001", "123456789", "admin");
        var h = servicio.notificar(EVENTO, "svc");

        assertEquals(EstadoEnvio.ENVIADO, h.estado());
        String mensaje = enviados.get(0);
        assertTrue(mensaje.startsWith("123456789|"));
        assertTrue(mensaje.contains("Ingeniería de Software"));
        assertTrue(mensaje.contains("Sección: A"));
        assertTrue(mensaje.contains("Examen"));
        assertTrue(mensaje.contains("16.50"));
        assertTrue(mensaje.contains("Recomendación: estudio"));
    }

    @Test
    void sinIaSeNotificaIgualSinRecomendacion() {
        iaDisponible = false;
        servicio.vincular("2021000001", "123456789", "admin");
        servicio.notificar(EVENTO, "svc");
        assertEquals(1, enviados.size());
        assertTrue(!enviados.get(0).contains("Recomendación"));
    }

    @Test
    void falloDeTelegramSeRegistraComoFallido() {
        telegramCaido = true;
        servicio.vincular("2021000001", "123456789", "admin");
        var h = servicio.notificar(EVENTO, "svc");
        assertEquals(EstadoEnvio.FALLIDO, h.estado());
        assertEquals("Sin conexión con Telegram", h.detalle());
    }

    @Test
    void correccionSeAnunciaComoNotaCorregidaYQuedaEnElHistorial() {
        servicio.vincular("2021000001", "123456789", "admin");
        var correccion = new NotaPublicadaEvento("2021000001", "Ana Torres", "INF-101", "Ingeniería de Software",
                "A", "2026-II", "Examen", 18, 17.1, 2, true);
        var h = servicio.notificar(correccion, "svc");

        assertTrue(enviados.get(0).contains("Nota corregida"));
        assertTrue(enviados.get(0).contains("18.00"));
        assertTrue(h.detalle().startsWith("Corrección de nota."));
        servicio.notificar(EVENTO, "svc");
        assertTrue(enviados.get(1).contains("Nueva nota publicada"));
    }

    @Test
    void soloSeVinculaUnEstudianteRegistrado() {
        var e = assertThrows(ReglaNegocioException.class, () -> servicio.vincular("1999000001", "123456789", "admin"));
        assertTrue(e.getMessage().contains("1999000001"));
        assertTrue(vinculos.isEmpty());
    }

    @Test
    void vinculoDesactivadoNoRecibeNotificacionesHastaReactivarlo() {
        servicio.vincular("2021000001", "123456789", "admin");
        var pausado = servicio.cambiarEstado("2021000001", false, "2021000001");
        assertFalse(pausado.activo());
        assertEquals("123456789", pausado.chatId());
        assertTrue(auditoria.contains("TELEGRAM_DESACTIVADO"));

        var h = servicio.notificar(EVENTO, "svc");
        assertEquals(EstadoEnvio.SIN_VINCULO, h.estado());
        assertEquals("El vínculo de Telegram está desactivado", h.detalle());
        assertTrue(enviados.isEmpty());

        servicio.cambiarEstado("2021000001", true, "admin");
        assertEquals(EstadoEnvio.ENVIADO, servicio.notificar(EVENTO, "svc").estado());
        assertTrue(auditoria.contains("TELEGRAM_ACTIVADO"));
    }

    @Test
    void cambiarEstadoSinVinculoEs404() {
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.cambiarEstado("2021000001", false, "admin"));
    }

    @Test
    void chatIdDebeSerNumerico() {
        assertThrows(ReglaNegocioException.class, () -> servicio.vincular("2021000001", "abc", "admin"));
    }

    // ---- vínculo por el bot: /start CODIGO ----

    @Test
    void elCodigoDeUnSoloUsoVinculaElChatQueLoEnvia() {
        var instrucciones = servicio.generarCodigo("2021000001", "estudiante");
        String codigo = instrucciones.codigo();
        assertTrue(codigo.matches("[A-Z2-9]{8}"));
        assertEquals("https://t.me/BotEpis?start=" + codigo, instrucciones.enlace());
        assertEquals("BotEpis", instrucciones.bot());
        assertFalse(instrucciones.simulado());
        assertEquals(LocalDateTime.of(2026, 12, 6, 15, 15), instrucciones.expira());
        assertTrue(auditoria.contains("TELEGRAM_CODIGO_GENERADO"));

        // se acepta en minúsculas, como lo escribiría alguien a mano
        String respuesta = servicio.atender("555666777", "/start " + codigo.toLowerCase());
        assertTrue(respuesta.startsWith("¡Listo!"));
        assertEquals("555666777|" + respuesta, enviados.get(0));
        var vinculo = servicio.buscar("2021000001");
        assertEquals("555666777", vinculo.chatId());
        assertTrue(vinculo.activo());
        assertTrue(auditoria.contains("TELEGRAM_VINCULADO"));

        // un solo uso: otro chat no puede reutilizarlo
        assertTrue(servicio.atender("999888777", "/start " + codigo).startsWith("El código no es válido"));
        assertEquals("555666777", servicio.buscar("2021000001").chatId());
    }

    @Test
    void elCodigoVenceALos15Minutos() {
        String codigo = servicio.generarCodigo("2021000001", "estudiante").codigo();
        instante = instante.plus(Duration.ofMinutes(15));
        assertTrue(servicio.atender("555666777", "/start " + codigo).startsWith("El código no es válido"));
        assertTrue(vinculos.isEmpty());
        assertTrue(codigos.isEmpty());
    }

    @Test
    void generarOtroCodigoInvalidaElAnterior() {
        String primero = servicio.generarCodigo("2021000001", "estudiante").codigo();
        String segundo = servicio.generarCodigo("2021000001", "estudiante").codigo();
        assertTrue(servicio.atender("555666777", "/start " + primero).startsWith("El código no es válido"));
        assertTrue(servicio.atender("555666777", "/start@BotEpis " + segundo).startsWith("¡Listo!"));
    }

    @Test
    void sinCodigoElBotExplicaComoVincularse() {
        assertTrue(servicio.atender("555666777", "hola").contains("Generar código"));
        assertTrue(servicio.atender("555666777", "/start").contains("Generar código"));
        assertTrue(vinculos.isEmpty());
        assertEquals(2, enviados.size());
    }

    @Test
    void vincularPorElBotReemplazaElChatYReactivaElVinculo() {
        servicio.vincular("2021000001", "111111", "admin");
        servicio.cambiarEstado("2021000001", false, "admin");
        String codigo = servicio.generarCodigo("2021000001", "estudiante").codigo();
        servicio.atender("222222", "/start " + codigo);
        assertEquals(1, vinculos.size());
        assertEquals("222222", vinculos.get(0).chatId());
        assertTrue(vinculos.get(0).activo());
    }

    @Test
    void noSeGeneraCodigoParaUnEstudianteInexistente() {
        assertThrows(ReglaNegocioException.class, () -> servicio.generarCodigo("1999000001", "admin"));
        assertTrue(codigos.isEmpty());
    }

    @Test
    void siTelegramNoRespondeElVinculoIgualSeGuarda() {
        String codigo = servicio.generarCodigo("2021000001", "estudiante").codigo();
        telegramCaido = true;
        assertTrue(servicio.atender("555666777", "/start " + codigo).startsWith("¡Listo!"));
        assertEquals("555666777", servicio.buscar("2021000001").chatId());
    }

    @Test
    void laSimulacionSoloFuncionaSinBotReal() {
        String codigo = servicio.generarCodigo("2021000001", "estudiante").codigo();
        assertThrows(ReglaNegocioException.class, () -> servicio.simular("555666777", "/start " + codigo));

        modoSimulado = true;
        var instrucciones = servicio.generarCodigo("2021000001", "estudiante");
        assertTrue(instrucciones.simulado());
        assertEquals(null, instrucciones.enlace());
        assertThrows(ReglaNegocioException.class, () -> servicio.simular("abc", "/start " + instrucciones.codigo()));
        assertTrue(servicio.simular("555666777", "/start " + instrucciones.codigo()).startsWith("¡Listo!"));
        assertEquals("555666777", servicio.buscar("2021000001").chatId());
    }

    @Test
    void resumenCuentaVinculosYEnviosDeCadaEstado() {
        servicio.notificar(EVENTO, "svc");                       // SIN_VINCULO
        servicio.vincular("2021000001", "123456789", "admin");
        servicio.notificar(EVENTO, "svc");                       // ENVIADO
        servicio.vincular("2021000002", "987654321", "admin");
        servicio.cambiarEstado("2021000002", false, "admin");

        var r = servicio.resumen();
        assertEquals(2, r.vinculos());
        assertEquals(1, r.vinculosActivos());
        assertEquals(2, r.envios());
        assertEquals(1L, r.enviosPorEstado().get(EstadoEnvio.ENVIADO));
        assertEquals(1L, r.enviosPorEstado().get(EstadoEnvio.SIN_VINCULO));
        assertEquals(0L, r.enviosPorEstado().get(EstadoEnvio.FALLIDO));
        assertEquals(4, r.enviosPorEstado().size());
    }

    @Test
    void revincularActualizaElMismoRegistro() {
        servicio.vincular("2021000001", "111111", "admin");
        servicio.vincular("2021000001", "222222", "admin");
        assertEquals(1, vinculos.size());
        assertEquals("222222", vinculos.get(0).chatId());
    }
}
