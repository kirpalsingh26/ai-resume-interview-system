package com.estimateai.ai;

import com.estimateai.config.AppProperties;
import com.estimateai.common.exception.ApiException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class AiModelClient {

    private final RestClient client;

    public AiModelClient(RestClient aiRestClient) {
        this.client = aiRestClient;
    }

    public Map<String, Object> extract(String filename, byte[] bytes, String contentType) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        }).contentType(MediaType.parseMediaType(contentType.contains("/") ? contentType : "application/octet-stream"));
        return post("/v1/extract", builder);
    }

    public Map<String, Object> match(Map<String, Object> left, Map<String, Object> right) {
        return postJson("/v1/match", Map.of("left", left, "right", right));
    }

    public Map<String, Object> generate(String prompt) {
        return postJson("/v1/generate-estimate", Map.of("prompt", prompt));
    }

    public Map<String, Object> assistant(String question, Map<String, Object> comparison) {
        return postJson("/v1/assistant", Map.of("question", question, "comparison", comparison));
    }

    private Map<String, Object> post(String path, MultipartBodyBuilder builder) {
        try {
            Map<String, Object> body = client.post()
                    .uri(path)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(builder.build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (body == null) {
                throw ApiException.badRequest("AI_EMPTY", "AI service returned an empty response.");
            }
            return body;
        } catch (RestClientException ex) {
            throw new ApiException("AI_UNAVAILABLE", "The AI service is unavailable.", 503, Map.of("reason", ex.getMessage()));
        }
    }

    private Map<String, Object> postJson(String path, Map<String, Object> payload) {
        try {
            Map<String, Object> body = client.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return body == null ? Map.of() : body;
        } catch (RestClientException ex) {
            throw new ApiException("AI_UNAVAILABLE", "The AI service is unavailable.", 503, Map.of("reason", ex.getMessage()));
        }
    }
}
