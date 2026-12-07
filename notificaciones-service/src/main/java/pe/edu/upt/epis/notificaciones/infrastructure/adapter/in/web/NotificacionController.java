package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.ConsultarHistorialUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.NotificarNotaUseCase;
import pe.edu.upt.epis.notificaciones.application.port.in.VincularTelegramUseCase;
import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.InstruccionesVinculo;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.notificaciones.domain.model.ResumenNotificaciones;
import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private static final String PROPIO_O_ADMIN = "hasRole('ADMINISTRADOR') or (hasRole('ESTUDIANTE') "
            + "and #codigo == authentication.principal.codigoEstudiante())";

    private final NotificarNotaUseCase notificar;
    private final VincularTelegramUseCase vincular;
    private final ConsultarHistorialUseCase historial;
    private final AtenderBotUseCase bot;

    public NotificacionController(NotificarNotaUseCase notificar, VincularTelegramUseCase vincular,
                                  ConsultarHistorialUseCase historial, AtenderBotUseCase bot) {
        this.notificar = notificar;
        this.vincular = vincular;
        this.historial = historial;
        this.bot = bot;
    }

    /** Lo invoca el MS Reportes de Notas (token de servicio) cuando se publica una nota. */
    @PostMapping("/nota")
    @PreAuthorize("hasAnyRole('SERVICIO','ADMINISTRADOR')")
    public HistorialEnvio notificarNota(@Valid @RequestBody NotaEventoRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return notificar.notificar(new NotaPublicadaEvento(r.codigoEstudiante(), r.nombreEstudiante(), r.codigoCurso(),
                r.nombreCurso(), r.seccion(), r.periodo(), r.evaluacion(), r.nota(), r.promedioCurso(),
                r.evaluacionesRegistradas(), Boolean.TRUE.equals(r.correccion())), u.username());
    }

    /**
     * Vínculo manual con un chatId conocido (soporte). El estudiante se vincula solo, con un código y el bot:
     * así nadie puede dirigir los avisos a un chat que no es suyo.
     */
    @PostMapping("/vinculos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public VinculoTelegram vincular(@Valid @RequestBody VinculoRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return vincular.vincular(r.codigoEstudiante(), r.chatId(), u.username());
    }

    /** Código de un solo uso (15 min) que el estudiante envía al bot con /start CODIGO. */
    @PostMapping("/vinculos/{codigo}/codigo")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(PROPIO_O_ADMIN)
    public InstruccionesVinculo generarCodigo(@PathVariable String codigo, @AuthenticationPrincipal JwtUsuario u) {
        return vincular.generarCodigo(codigo, u.username());
    }

    /** Solo en modo simulado (sin TELEGRAM_BOT_TOKEN): procesa el mensaje como si se hubiera escrito al bot. */
    @PostMapping("/telegram/simular")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ESTUDIANTE')")
    public Map<String, String> simular(@Valid @RequestBody MensajeBotRequest r) {
        return Map.of("respuesta", bot.simular(r.chatId().trim(), r.texto()));
    }

    @GetMapping("/vinculos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<VinculoTelegram> vinculos() {
        return vincular.listar();
    }

    @GetMapping("/vinculos/{codigo}")
    @PreAuthorize(PROPIO_O_ADMIN)
    public VinculoTelegram vinculo(@PathVariable String codigo) {
        return vincular.buscar(codigo);
    }

    /** Pausa (activo=false) o reanuda las notificaciones sin borrar el vínculo. */
    @PatchMapping("/vinculos/{codigo}/estado")
    @PreAuthorize(PROPIO_O_ADMIN)
    public VinculoTelegram cambiarEstado(@PathVariable String codigo, @RequestParam boolean activo,
                                         @AuthenticationPrincipal JwtUsuario u) {
        return vincular.cambiarEstado(codigo, activo, u.username());
    }

    /** Totales para el panel del administrador. */
    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResumenNotificaciones resumen() {
        return historial.resumen();
    }

    @GetMapping("/historial")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<HistorialEnvio> ultimos(@RequestParam(defaultValue = "100") int limite) {
        return historial.ultimos(limite);
    }

    /** Los avisos llevan las notas de todos los cursos: solo los ve el propio estudiante o el administrador. */
    @GetMapping("/historial/{codigo}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or #codigo == authentication.principal.codigoEstudiante()")
    public List<HistorialEnvio> deEstudiante(@PathVariable String codigo) {
        return historial.deEstudiante(codigo);
    }

    public record MensajeBotRequest(@NotBlank @Size(max = 25) String chatId, @NotBlank @Size(max = 200) String texto) {
    }

    public record VinculoRequest(@NotBlank @Size(max = 20) String codigoEstudiante,
                                 @NotBlank @Size(max = 25) String chatId) {
    }

    public record NotaEventoRequest(@NotBlank String codigoEstudiante, @NotBlank String nombreEstudiante,
                                    @NotBlank String codigoCurso, @NotBlank String nombreCurso,
                                    @NotBlank String seccion, @NotBlank String periodo, @NotBlank String evaluacion,
                                    @NotNull Double nota, @NotNull Double promedioCurso,
                                    int evaluacionesRegistradas,
                                    // opcional: si no llega se trata como nota nueva
                                    Boolean correccion) {
    }
}
