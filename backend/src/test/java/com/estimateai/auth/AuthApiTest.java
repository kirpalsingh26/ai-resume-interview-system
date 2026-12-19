package com.estimateai.auth;

import com.estimateai.billing.domain.SubscriptionPlan;
import com.estimateai.billing.repository.SubscriptionPlanRepository;
import com.estimateai.user.domain.Role;
import com.estimateai.user.domain.RoleCode;
import com.estimateai.user.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthApiTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    RoleRepository roles;
    @Autowired
    SubscriptionPlanRepository plans;

    @BeforeEach
    void seed() {
        if (roles.findByCode(RoleCode.USER).isEmpty()) {
            for (RoleCode code : RoleCode.values()) {
                Role role = new Role();
                role.setCode(code);
                role.setName(code.name());
                roles.save(role);
            }
        }
        if (plans.findByCode("FREE").isEmpty()) {
            SubscriptionPlan plan = new SubscriptionPlan();
            plan.setCode("FREE");
            plan.setName("Free");
            plan.setPriceMonthly(BigDecimal.ZERO);
            plan.setCurrency("INR");
            plan.setComparisonsPerPeriod(4);
            plan.setPeriod("WEEK");
            plan.setMaxEstimatesPerComparison(2);
            plan.setSortOrder(10);
            plans.save(plan);
        }
    }

    @Test
    void registerLoginAndLoadCurrentUser() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Asha Rao",
                                  "email": "asha@example.com",
                                  "password": "SecurePass12",
                                  "companyName": "Rao Interiors"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value("asha@example.com"))
                .andExpect(jsonPath("$.data.user.companyName").value("Rao Interiors"));

        var login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "asha@example.com",
                                  "password": "SecurePass12"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        mockMvc.perform(get("/api/v1/users/me").cookie(login.getResponse().getCookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Asha Rao"));

        mockMvc.perform(get("/api/v1/dashboard").cookie(login.getResponse().getCookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plan.code").value("FREE"))
                .andExpect(jsonPath("$.data.availableCredits").value(0))
                .andExpect(jsonPath("$.data.remainingComparisons").value(4));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String body = """
                {"fullName":"Asha Rao","email":"dup@example.com","password":"SecurePass12"}
                """;
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_IN_USE"));
    }

    @Test
    void weakPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Asha Rao","email":"weak@example.com","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(containsString("VALID")));
    }

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }
}
