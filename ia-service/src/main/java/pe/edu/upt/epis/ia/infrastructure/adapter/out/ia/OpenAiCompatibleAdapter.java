package pe.edu.upt.epis.ia.infrastructure.adapter.out.ia;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.ia.application.port.out.GeneradorIAPort;
import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;
import pe.edu.upt.epis.ia.domain.model.TextoIA;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Cliente del API /chat/completions de OpenAI o de cualquier servidor local compatible (p. ej. Ollama). */
class OpenAiCompatibleAdapter implements GeneradorIAPort {

    private static final Logger LOG = LoggerFactory.getLogger(OpenAiCompatibleAdapter.class);
    private static final String SISTEMA = "Eres un tutor académico. Responde SOLO un objeto JSON con las claves "
            + "resumenDesempeno, recomendacionEstudio y sugerenciaRefuerzo. Cada valor debe ser una frase breve "
            + "en español (máximo 200 caracteres). La escala de notas es de 0 a 20 y se aprueba con 11.";

    private final RestClient cliente;
    private final ObjectMapper mapper;
    private final String modelo;

    OpenAiCompatibleAdapter(RestClient cliente, ObjectMapper mapper, String modelo) {
        this.cliente = cliente;
        this.mapper = mapper;
        this.modelo = modelo;
    }

    @Override
    public Optional<TextoIA> generar(SolicitudRecomendacion s) {
        String pedido = String.format("Curso: %s. Evaluación: %s. Nota: %.2f. Promedio actual del curso: %.2f "
                        + "(%d evaluaciones registradas).", s.curso(), s.evaluacion(), s.nota(),
                s.promedioCurso(), s.evaluacionesRegistradas());
        Map<String, Object> cuerpo = Map.of(
                "model", modelo,
                "temperature", 0.4,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(Map.of("role", "system", "content", SISTEMA),
                        Map.of("role", "user", "content", pedido)));
        try {
            JsonNode respuesta = cliente.post().uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON).body(cuerpo)
                    .retrieve().body(JsonNode.class);
            String contenido = respuesta == null ? "" : respuesta.path("choices").path(0)
                    .path("message").path("content").asText("");
            JsonNode json = mapper.readTree(contenido);
            TextoIA texto = new TextoIA(json.path("resumenDesempeno").asText(""),
                    json.path("recomendacionEstudio").asText(""), json.path("sugerenciaRefuerzo").asText(""));
            boolean completo = !texto.resumenDesempeno().isBlank() && !texto.recomendacionEstudio().isBlank()
                    && !texto.sugerenciaRefuerzo().isBlank();
            return completo ? Optional.of(texto) : Optional.empty();
        } catch (RestClientException | JsonProcessingException e) {
            LOG.warn("La IA no respondió correctamente, se usarán las reglas: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
