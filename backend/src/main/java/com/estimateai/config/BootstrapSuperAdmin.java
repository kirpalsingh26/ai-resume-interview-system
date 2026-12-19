package com.estimateai.config;

import com.estimateai.billing.domain.CreditWallet;
import com.estimateai.billing.domain.Subscription;
import com.estimateai.billing.domain.SubscriptionStatus;
import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.billing.repository.SubscriptionRepository;
import com.estimateai.user.domain.RoleCode;
import com.estimateai.user.domain.UserAccount;
import com.estimateai.user.domain.UserStatus;
import com.estimateai.user.repository.RoleRepository;
import com.estimateai.user.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;

@Component
public class BootstrapSuperAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapSuperAdmin.class);

    private final AppProperties properties;
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final SubscriptionPlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final CreditWalletRepository wallets;
    private final PasswordEncoder passwordEncoder;

    public BootstrapSuperAdmin(
            AppProperties properties,
            UserAccountRepository users,
            RoleRepository roles,
            SubscriptionPlanRepository plans,
            SubscriptionRepository subscriptions,
            CreditWalletRepository wallets,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.users = users;
        this.roles = roles;
        this.plans = plans;
        this.subscriptions = subscriptions;
        this.wallets = wallets;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = properties.bootstrap().superAdminEmail();
        String password = properties.bootstrap().superAdminPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (users.existsByEmailIgnoreCase(email)) {
            return;
        }
        UserAccount user = new UserAccount();
        user.setEmail(email.trim().toLowerCase());
        user.setFullName("Platform Super Admin");
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerifiedAt(Instant.now());
        user.setRoles(new HashSet<>());
        user.getRoles().add(roles.findByCode(RoleCode.SUPER_ADMIN).orElseThrow());
        user.getRoles().add(roles.findByCode(RoleCode.ADMIN).orElseThrow());
        users.save(user);

        var plan = plans.findByCode("BUSINESS").or(() -> plans.findByCode("FREE")).orElseThrow();
        Subscription subscription = new Subscription();
        subscription.setUser(user);
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(Instant.now());
        subscriptions.save(subscription);

        CreditWallet wallet = new CreditWallet();
        wallet.setUser(user);
        wallet.setBalance(0);
        wallets.save(wallet);
        log.info("Bootstrapped SUPER_ADMIN account for {}", email);
    }
}
