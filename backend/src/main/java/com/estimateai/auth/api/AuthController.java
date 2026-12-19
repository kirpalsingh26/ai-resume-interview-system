package com.estimateai.auth.api;

import com.estimateai.auth.dto.AuthResponse;
import com.estimateai.auth.dto.ChangePasswordRequest;
import com.estimateai.auth.dto.ForgotPasswordRequest;
import com.estimateai.auth.dto.LoginRequest;
import com.estimateai.auth.dto.RegisterRequest;
import com.estimateai.auth.dto.ResendVerificationRequest;
import com.estimateai.auth.dto.ResetPasswordRequest;
import com.estimateai.auth.dto.VerifyEmailRequest;
import com.estimateai.auth.service.AuthService;
import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccessResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                     HttpServletRequest http,
                                                     HttpServletResponse response) {
        return ApiSuccessResponse.of(authService.register(request, http, response));
    }

    @PostMapping("/login")
    public ApiSuccessResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                                  HttpServletRequest http,
                                                  HttpServletResponse response) {
        return ApiSuccessResponse.of(authService.login(request, http, response));
    }

    @PostMapping("/refresh")
    public ApiSuccessResponse<AuthResponse> refresh(HttpServletRequest http, HttpServletResponse response) {
        return ApiSuccessResponse.of(authService.refresh(http, response));
    }

    @PostMapping("/logout")
    public ApiSuccessResponse<Void> logout(HttpServletRequest http,
                                           HttpServletResponse response,
                                           @AuthenticationPrincipal AuthenticatedUser principal) {
        authService.logout(http, response, principal);
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/verify-email")
    public ApiSuccessResponse<Void> verify(@Valid @RequestBody VerifyEmailRequest request) {
        authService.verifyEmail(request);
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/resend-verification")
    public ApiSuccessResponse<Void> resend(@Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerification(request);
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/forgot-password")
    public ApiSuccessResponse<Void> forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/reset-password")
    public ApiSuccessResponse<Void> reset(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiSuccessResponse.of(null);
    }

    @PostMapping("/change-password")
    public ApiSuccessResponse<Void> change(@AuthenticationPrincipal AuthenticatedUser principal,
                                           @Valid @RequestBody ChangePasswordRequest request,
                                           HttpServletRequest http) {
        authService.changePassword(principal, request, http);
        return ApiSuccessResponse.of(null);
    }
}
