package com.estimateai.security;

import com.estimateai.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void roundTripsUserIdAndTokenVersion() {
        AppProperties properties = new AppProperties(
                "http://localhost:3000",
                new AppProperties.Cors("http://localhost:3000"),
                new AppProperties.Jwt("test-jwt-secret-key-that-is-at-least-thirty-two-chars", 900, 604800),
                new AppProperties.Cookie(false),
                new AppProperties.Ai("http://localhost:8081", "secret"),
                new AppProperties.Mail("noreply@localhost"),
                new AppProperties.Bootstrap("", ""),
                new AppProperties.RateLimit(20, 120),
                new AppProperties.Storage("./data/storage", "dev-storage-signing-secret-change"),
                new AppProperties.Razorpay("", "", "")
        );
        JwtService jwt = new JwtService(properties);
        UUID userId = UUID.randomUUID();
        String token = jwt.createAccessToken(userId, "user@example.com", 3);
        assertThat(jwt.parseUserId(token)).isEqualTo(userId);
        assertThat(((Number) jwt.parse(token).get("tv")).intValue()).isEqualTo(3);
    }

    @Test
    void passwordsAreHashedWithBcrypt() {
        var encoder = new BCryptPasswordEncoder(12);
        String hash = encoder.encode("SecurePass12");
        assertThat(hash).startsWith("$2");
        assertThat(hash).doesNotContain("SecurePass12");
        assertThat(encoder.matches("SecurePass12", hash)).isTrue();
    }
}
