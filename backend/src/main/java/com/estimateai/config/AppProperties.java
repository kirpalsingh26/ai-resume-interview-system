package com.estimateai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String publicUrl,
        Cors cors,
        Jwt jwt,
        Cookie cookie,
        Ai ai,
        Mail mail,
        Bootstrap bootstrap,
        RateLimit rateLimit,
        Storage storage,
        Razorpay razorpay
) {
    public record Cors(@DefaultValue("http://localhost:3000") String origins) {
        public List<String> originList() {
            return List.of(origins.split("\\s*,\\s*"));
        }
    }

    public record Jwt(String secret, @DefaultValue("900") long accessTtlSeconds, @DefaultValue("604800") long refreshTtlSeconds) {}

    public record Cookie(@DefaultValue("false") boolean secure) {}

    public record Ai(String baseUrl, String secret) {}

    public record Mail(String from) {}

    public record Bootstrap(String superAdminEmail, String superAdminPassword) {}

    public record RateLimit(@DefaultValue("20") int authPerMinute, @DefaultValue("120") int apiPerMinute) {}

    public record Storage(
            @DefaultValue("./data/storage") String localPath,
            @DefaultValue("dev-storage-signing-secret-change") String signingSecret
    ) {}

    public record Razorpay(String keyId, String keySecret, String webhookSecret) {}
}
