package com.estimateai.auth.service;

import com.estimateai.audit.service.AuditService;
import com.estimateai.auth.domain.EmailVerificationToken;
import com.estimateai.auth.domain.PasswordResetToken;
import com.estimateai.auth.domain.RefreshToken;
import com.estimateai.auth.dto.AuthResponse;
import com.estimateai.auth.dto.ChangePasswordRequest;
import com.estimateai.auth.dto.ForgotPasswordRequest;
import com.estimateai.auth.dto.LoginRequest;
import com.estimateai.auth.dto.RegisterRequest;
import com.estimateai.auth.dto.ResendVerificationRequest;
import com.estimateai.auth.dto.ResetPasswordRequest;
import com.estimateai.auth.dto.VerifyEmailRequest;
import com.estimateai.auth.repository.EmailVerificationTokenRepository;
import com.estimateai.auth.repository.PasswordResetTokenRepository;
import com.estimateai.auth.repository.RefreshTokenRepository;
import com.estimateai.billing.domain.CreditWallet;
import com.estimateai.billing.domain.Subscription;
import com.estimateai.billing.domain.SubscriptionStatus;
import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.common.crypto.TokenHasher;
import com.estimateai.common.exception.ApiException;
import com.estimateai.company.domain.Company;
import com.estimateai.company.domain.CompanyStatus;
import com.estimateai.company.repository.CompanyRepository;
import com.estimateai.config.AppProperties;
import com.estimateai.security.AuthenticatedUser;
import com.estimateai.security.JwtService;
import com.estimateai.user.domain.RoleCode;
import com.estimateai.user.domain.UserAccount;
import com.estimateai.user.domain.UserStatus;
import com.estimateai.user.mapper.UserMapper;
import com.estimateai.user.repository.RoleRepository;
import com.estimateai.user.repository.UserAccountRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final CompanyRepository companies;
    private final SubscriptionPlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final CreditWalletRepository wallets;
    private final RefreshTokenRepository refreshTokens;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenHasher tokenHasher;
    private final JwtService jwtService;
    private final AuthCookieService cookies;
    private final MailService mailService;
    private final AuditService auditService;
    private final UserMapper userMapper;
    private final AppProperties properties;

    public AuthService(
            UserAccountRepository users,
            RoleRepository roles,
            CompanyRepository companies,
            SubscriptionPlanRepository plans,
            SubscriptionRepository subscriptions,
            CreditWalletRepository wallets,
            RefreshTokenRepository refreshTokens,
            EmailVerificationTokenRepository verificationTokens,
            PasswordResetTokenRepository resetTokens,
            PasswordEncoder passwordEncoder,
            TokenHasher tokenHasher,
            JwtService jwtService,
            AuthCookieService cookies,
            MailService mailService,
            AuditService auditService,
            UserMapper userMapper,
            AppProperties properties
    ) {
        this.users = users;
        this.roles = roles;
        this.companies = companies;
        this.plans = plans;
        this.subscriptions = subscriptions;
        this.wallets = wallets;
        this.refreshTokens = refreshTokens;
        this.verificationTokens = verificationTokens;
        this.resetTokens = resetTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenHasher = tokenHasher;
        this.jwtService = jwtService;
        this.cookies = cookies;
        this.mailService = mailService;
        this.auditService = auditService;
        this.userMapper = userMapper;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletRequest http, HttpServletResponse response) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_IN_USE", "An account with this email already exists.");
        }
        if (!isStrongPassword(request.password())) {
            throw ApiException.badRequest("WEAK_PASSWORD", "Password must be at least 10 characters and include letters and numbers.");
        }

        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(new HashSet<>(Set.of(roles.findByCode(RoleCode.USER).orElseThrow())));

        if (request.companyName() != null && !request.companyName().isBlank()) {
            Company company = new Company();
            company.setName(request.companyName().trim());
            company.setStatus(CompanyStatus.ACTIVE);
            companies.save(company);
            user.setCompany(company);
            user.getRoles().add(roles.findByCode(RoleCode.BUSINESS_USER).orElseThrow());
        }

        users.save(user);
        provisionFreePlan(user);
        issueSession(user, http, response);
        sendVerification(user);
        auditService.record(user.getId(), companyId(user), "USER_REGISTERED", "User", user.getId().toString(), http, Map.of());
        return toAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        UserAccount user = users.findActiveByEmailWithRoles(request.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials."));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid credentials.");
        }
        if (!user.isActive()) {
            throw ApiException.unauthorized("This account is not active.");
        }
        user.setLastLoginAt(Instant.now());
        issueSession(user, http, response);
        auditService.record(user.getId(), companyId(user), "USER_LOGIN", "User", user.getId().toString(), http, Map.of());
        return toAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(HttpServletRequest http, HttpServletResponse response) {
        String raw = readCookie(http, AuthCookieService.REFRESH_COOKIE);
        if (raw == null) {
            throw ApiException.unauthorized("Refresh token is missing.");
        }
        RefreshToken stored = refreshTokens.findByTokenHash(tokenHasher.sha256(raw))
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid."));
        if (!stored.isActive()) {
            refreshTokens.revokeFamily(stored.getFamilyId(), Instant.now());
            cookies.clear(response);
            throw ApiException.unauthorized("Refresh token reuse detected. Please sign in again.");
        }
        UserAccount user = users.findActiveByIdWithRoles(stored.getUser().getId())
                .orElseThrow(() -> ApiException.unauthorized("User is no longer active."));
        stored.setRevokedAt(Instant.now());
        SessionTokens tokens = createTokens(user, stored.getFamilyId(), http);
        stored.setReplacedById(tokens.refreshEntity().getId());
        cookies.write(response, tokens.accessToken(), tokens.rawRefresh());
        return toAuthResponse(user);
    }

    @Transactional
    public void logout(HttpServletRequest http, HttpServletResponse response, AuthenticatedUser principal) {
        String raw = readCookie(http, AuthCookieService.REFRESH_COOKIE);
        if (raw != null) {
            refreshTokens.findByTokenHash(tokenHasher.sha256(raw)).ifPresent(token -> token.setRevokedAt(Instant.now()));
        }
        if (principal != null) {
            refreshTokens.revokeAllForUser(principal.getId(), Instant.now());
            auditService.record(principal.getId(), principal.getCompanyId(), "USER_LOGOUT", "User", principal.getId().toString(), http, Map.of());
        }
        cookies.clear(response);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        EmailVerificationToken token = verificationTokens.findByTokenHash(tokenHasher.sha256(request.token()))
                .orElseThrow(() -> ApiException.badRequest("INVALID_TOKEN", "Verification token is invalid."));
        if (!token.isUsable()) {
            throw ApiException.badRequest("TOKEN_EXPIRED", "Verification token has expired.");
        }
        token.setConsumedAt(Instant.now());
        token.getUser().setEmailVerifiedAt(Instant.now());
    }

    @Transactional
    public void resendVerification(ResendVerificationRequest request) {
        users.findActiveByEmailWithRoles(request.email().trim()).ifPresent(user -> {
            if (!user.isEmailVerified()) {
                sendVerification(user);
            }
        });
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        users.findActiveByEmailWithRoles(request.email().trim()).ifPresent(user -> {
            String raw = tokenHasher.randomToken();
            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setTokenHash(tokenHasher.sha256(raw));
            token.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
            resetTokens.save(token);
            String link = properties.publicUrl() + "/reset-password?token=" + raw;
            mailService.send(user.getEmail(), "Reset your EstimateAI password",
                    "Use this link to reset your password. It expires in 1 hour.\n\n" + link);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!isStrongPassword(request.password())) {
            throw ApiException.badRequest("WEAK_PASSWORD", "Password must be at least 10 characters and include letters and numbers.");
        }
        PasswordResetToken token = resetTokens.findByTokenHash(tokenHasher.sha256(request.token()))
                .orElseThrow(() -> ApiException.badRequest("INVALID_TOKEN", "Reset token is invalid."));
        if (!token.isUsable()) {
            throw ApiException.badRequest("TOKEN_EXPIRED", "Reset token has expired.");
        }
        token.setConsumedAt(Instant.now());
        UserAccount user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(Instant.now());
        user.setTokenVersion(user.getTokenVersion() + 1);
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
    }

    @Transactional
    public void changePassword(AuthenticatedUser principal, ChangePasswordRequest request, HttpServletRequest http) {
        UserAccount user = users.findActiveByIdWithRoles(principal.getId()).orElseThrow();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("INVALID_PASSWORD", "Current password is incorrect.");
        }
        if (!isStrongPassword(request.newPassword())) {
            throw ApiException.badRequest("WEAK_PASSWORD", "Password must be at least 10 characters and include letters and numbers.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now());
        user.setTokenVersion(user.getTokenVersion() + 1);
        refreshTokens.revokeAllForUser(user.getId(), Instant.now());
        auditService.record(user.getId(), companyId(user), "PASSWORD_CHANGED", "User", user.getId().toString(), http, Map.of());
    }

    private void provisionFreePlan(UserAccount user) {
        var plan = plans.findByCode("FREE").orElseThrow(() -> new IllegalStateException("FREE plan is missing"));
        Subscription subscription = new Subscription();
        subscription.setUser(user);
        subscription.setCompany(user.getCompany());
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(Instant.now());
        subscriptions.save(subscription);

        CreditWallet wallet = new CreditWallet();
        wallet.setUser(user);
        wallet.setCompany(user.getCompany());
        wallet.setBalance(0);
        wallets.save(wallet);
    }

    private void sendVerification(UserAccount user) {
        String raw = tokenHasher.randomToken();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setTokenHash(tokenHasher.sha256(raw));
        token.setExpiresAt(Instant.now().plus(Duration.ofHours(24)));
        verificationTokens.save(token);
        String link = properties.publicUrl() + "/verify-email?token=" + raw;
        mailService.send(user.getEmail(), "Verify your EstimateAI email",
                "Confirm your email address by opening this link:\n\n" + link);
    }

    private void issueSession(UserAccount user, HttpServletRequest http, HttpServletResponse response) {
        SessionTokens tokens = createTokens(user, UUID.randomUUID(), http);
        cookies.write(response, tokens.accessToken(), tokens.rawRefresh());
    }

    private SessionTokens createTokens(UserAccount user, UUID familyId, HttpServletRequest http) {
        String rawRefresh = tokenHasher.randomToken();
        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(tokenHasher.sha256(rawRefresh));
        entity.setFamilyId(familyId);
        entity.setExpiresAt(Instant.now().plusSeconds(properties.jwt().refreshTtlSeconds()));
        if (http != null) {
            entity.setIpAddress(http.getRemoteAddr());
            entity.setUserAgent(http.getHeader("User-Agent"));
        }
        refreshTokens.save(entity);
        String access = jwtService.createAccessToken(user.getId(), user.getEmail(), user.getTokenVersion());
        return new SessionTokens(access, rawRefresh, entity);
    }

    private AuthResponse toAuthResponse(UserAccount user) {
        return new AuthResponse(userMapper.toResponse(user), properties.jwt().accessTtlSeconds());
    }

    private static UUID companyId(UserAccount user) {
        return user.getCompany() == null ? null : user.getCompany().getId();
    }

    private static String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        return Arrays.stream(request.getCookies())
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private static boolean isStrongPassword(String password) {
        return password != null
                && password.length() >= 10
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record SessionTokens(String accessToken, String rawRefresh, RefreshToken refreshEntity) {}
}
