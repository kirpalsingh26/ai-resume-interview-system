package com.estimateai.company.service;

import com.estimateai.common.exception.ApiException;
import com.estimateai.company.domain.Company;
import com.estimateai.company.domain.CompanyStatus;
import com.estimateai.company.dto.CompanyResponse;
import com.estimateai.company.dto.UpsertCompanyRequest;
import com.estimateai.company.repository.CompanyRepository;
import com.estimateai.security.AuthenticatedUser;
import com.estimateai.user.domain.RoleCode;
import com.estimateai.user.repository.RoleRepository;
import com.estimateai.user.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private final CompanyRepository companies;
    private final UserAccountRepository users;
    private final RoleRepository roles;

    public CompanyService(CompanyRepository companies, UserAccountRepository users, RoleRepository roles) {
        this.companies = companies;
        this.users = users;
        this.roles = roles;
    }

    @Transactional(readOnly = true)
    public CompanyResponse current(AuthenticatedUser principal) {
        var user = users.findActiveByIdWithRoles(principal.getId()).orElseThrow();
        if (user.getCompany() == null) {
            throw ApiException.notFound("Company");
        }
        return toResponse(user.getCompany());
    }

    @Transactional
    public CompanyResponse upsert(AuthenticatedUser principal, UpsertCompanyRequest request) {
        var user = users.findActiveByIdWithRoles(principal.getId()).orElseThrow();
        Company company = user.getCompany();
        if (company == null) {
            company = new Company();
            company.setStatus(CompanyStatus.ACTIVE);
        }
        company.setName(request.name().trim());
        company.setLegalName(blankToNull(request.legalName()));
        company.setGstin(blankToNull(request.gstin()));
        company.setEmail(blankToNull(request.email()));
        company.setPhone(blankToNull(request.phone()));
        company.setWebsite(blankToNull(request.website()));
        company.setBrandingName(blankToNull(request.brandingName()));
        companies.save(company);
        user.setCompany(company);
        if (user.getRoles() == null) {
            user.setRoles(new java.util.HashSet<>());
        }
        user.getRoles().add(roles.findByCode(RoleCode.BUSINESS_USER).orElseThrow());
        return toResponse(company);
    }

    private static CompanyResponse toResponse(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getLegalName(),
                company.getGstin(),
                company.getEmail(),
                company.getPhone(),
                company.getWebsite(),
                company.getBrandingName(),
                company.getStatus().name()
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
