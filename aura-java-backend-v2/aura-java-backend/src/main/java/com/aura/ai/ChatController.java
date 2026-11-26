package com.aura.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${allowed.origin:*}")
    private String allowedOrigin;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "Aura AI Java Backend");
    }

    @CrossOrigin(origins = "*")
    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, Object> payload) {
        try {
            if (geminiApiKey == null || geminiApiKey.isBlank()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("reply", "Server nije konfigurisan: nedostaje GEMINI_API_KEY environment promenljiva."));
            }

            String prompt = payload.get("prompt") != null ? payload.get("prompt").toString().trim() : "";
            if (prompt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("reply", "Poruka ne može biti prazna."));
            }

            ObjectNode root = mapper.createObjectNode();
            ArrayNode contents = root.putArray("contents");

            Object historyObj = payload.get("history");
            if (historyObj instanceof List<?> list) {
                int start = Math.max(0, list.size() - 10);
                for (int i = start; i < list.size(); i++) {
                    Object item = list.get(i);
                    if (item instanceof Map<?, ?> msgMap) {
                        Object roleObj = msgMap.get("role");
                        Object textObj = msgMap.get("text");
                        if (roleObj != null && textObj != null) {
                            String role = "user".equals(roleObj.toString()) ? "user" : "model";
                            ObjectNode entry = contents.addObject();
                            entry.put("role", role);
                            entry.putArray("parts").addObject().put("text", textObj.toString());
                        }
                    }
                }
            }

            if (contents.isEmpty() || !prompt.equals(contents.get(contents.size() - 1).path("parts").get(0).path("text").asText())) {
                ObjectNode userEntry = contents.addObject();
                userEntry.put("role", "user");
                userEntry.putArray("parts").addObject().put("text", prompt);
            }

            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", geminiApiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(root)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                        .body(Map.of("reply", "Greška sa AI servisa (status " + response.statusCode() + ")."));
            }

            JsonNode json = mapper.readTree(response.body());
            String reply = json.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if (reply.isBlank()) {
                reply = "AI model nije vratio tekstualni odgovor.";
            }

            return ResponseEntity.ok(Map.of("reply", reply));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("reply", "Greška na Java serveru: " + e.getMessage()));
        }
    }
}
