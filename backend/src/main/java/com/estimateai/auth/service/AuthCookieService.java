package com.estimateai.auth.service;

import com.estimateai.config.AppProperties;
import com.estimateai.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieService {

    public static final String REFRESH_COOKIE = "ea_refresh";

    private final AppProperties properties;

    public AuthCookieService(AppProperties properties) {
        this.properties = properties;
    }

    public void write(HttpServletResponse response, String accessToken, String refreshToken) {
        boolean secure = properties.cookie().secure();
        ResponseCookie access = ResponseCookie.from(JwtAuthenticationFilter.ACCESS_COOKIE, accessToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofSeconds(properties.jwt().accessTtlSeconds()))
                .build();
        ResponseCookie refresh = ResponseCookie.from(REFRESH_COOKIE, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.ofSeconds(properties.jwt().refreshTtlSeconds()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, access.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refresh.toString());
    }

    public void clear(HttpServletResponse response) {
        boolean secure = properties.cookie().secure();
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(JwtAuthenticationFilter.ACCESS_COOKIE, "")
                .httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(0).build().toString());
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true).secure(secure).sameSite("Lax").path("/api/v1/auth").maxAge(0).build().toString());
    }
}
