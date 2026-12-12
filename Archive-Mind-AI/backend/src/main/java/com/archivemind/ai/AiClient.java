package com.archivemind.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thin client for the Python AI microservice. Every call degrades gracefully:
 * when the service (or a model engine) is unavailable, an explicit
 * {@code available=false} result and warning are returned rather than throwing,
 * so archival workflows never lose data because AI is offline.
 */
@Service
public class AiClient {

    private final RestClient rest;

    public AiClient(@Value("${archivemind.ai.base-url}") String baseUrl,
                    @Value("${archivemind.ai.timeout-ms}") int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(timeoutMs);
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};

    public Map<String, Object> health() {
        try {
            Map<String, Object> body = rest.get().uri("/health").retrieve().body(MAP);
            return body == null ? unavailable("Empty health response") : body;
        } catch (Exception e) {
            return unavailable(e.getMessage());
        }
    }

    public Map<String, Object> extractOcr(MultipartFile file, String language, String groundTruth) {
        try {
            return extractOcr(file.getBytes(), file.getOriginalFilename(), file.getContentType(), language, groundTruth);
        } catch (IOException e) {
            return unavailable("Could not read upload: " + e.getMessage());
        }
    }

    public Map<String, Object> extractOcr(byte[] bytes, String filename, String contentType,
                                          String language, String groundTruth) {
        try {
            MultipartBodyBuilder b = new MultipartBodyBuilder();
            b.part("file", new NamedByteArrayResource(bytes, filename))
                    .contentType(MediaType.parseMediaType(contentType == null ? "application/octet-stream" : contentType));
            if (language != null) b.part("language", language);
            if (groundTruth != null && !groundTruth.isBlank()) b.part("ground_truth", groundTruth);
            Map<String, Object> body = rest.post().uri("/api/v1/ocr/extract")
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(b.build()).retrieve().body(MAP);
            return body == null ? unavailable("Empty OCR response") : body;
        } catch (Exception e) {
            return unavailable("OCR service unavailable: " + e.getMessage());
        }
    }

    public Map<String, Object> handwriting(MultipartFile file) {
        try {
            return handwriting(file.getBytes(), file.getOriginalFilename(), file.getContentType());
        } catch (IOException e) {
            return unavailable("Could not read upload: " + e.getMessage());
        }
    }

    public Map<String, Object> handwriting(byte[] bytes, String filename, String contentType) {
        try {
            MultipartBodyBuilder b = new MultipartBodyBuilder();
            b.part("file", new NamedByteArrayResource(bytes, filename))
                    .contentType(MediaType.parseMediaType(contentType == null ? "application/octet-stream" : contentType));
            Map<String, Object> body = rest.post().uri("/api/v1/ocr/handwriting")
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(b.build()).retrieve().body(MAP);
            return body == null ? unavailable("Empty handwriting response") : body;
        } catch (Exception e) {
            return unavailable("Handwriting service unavailable: " + e.getMessage());
        }
    }

    public Map<String, Object> classify(String text) {
        return postJson("/api/v1/classify/document", Map.of("text", text == null ? "" : text));
    }

    public Map<String, Object> extractMetadata(String text) {
        return postJson("/api/v1/metadata/extract", Map.of("text", text == null ? "" : text));
    }

    public Map<String, Object> embed(String text) {
        return postJson("/api/v1/embeddings", Map.of("text", text == null ? "" : text));
    }

    public Map<String, Object> summarize(String text, int maxSentences) {
        return postJson("/api/v1/summarize", Map.of("text", text == null ? "" : text, "max_sentences", maxSentences));
    }

    public Map<String, Object> similar(String query, List<Map<String, Object>> documents) {
        return postJson("/api/v1/search/similar", Map.of("query", query, "documents", documents));
    }

    private Map<String, Object> postJson(String uri, Map<String, Object> payload) {
        try {
            Map<String, Object> body = rest.post().uri(uri)
                    .contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(MAP);
            return body == null ? unavailable("Empty response from " + uri) : body;
        } catch (Exception e) {
            return unavailable("AI service unavailable at " + uri + ": " + e.getMessage());
        }
    }

    private static Map<String, Object> unavailable(String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("available", false);
        m.put("warning", message);
        return m;
    }

    private static final class NamedByteArrayResource extends org.springframework.core.io.ByteArrayResource {
        private final String filename;

        NamedByteArrayResource(byte[] bytes, String filename) {
            super(bytes);
            this.filename = filename == null ? "upload.bin" : filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
