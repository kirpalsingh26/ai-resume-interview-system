package com.estimateai.user.mapper;

import com.estimateai.user.domain.Role;
import com.estimateai.user.domain.UserAccount;
import com.estimateai.user.dto.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.isEmailVerified(),
                user.getStatus().name(),
                user.getCompany() == null ? null : user.getCompany().getId(),
                user.getCompany() == null ? null : user.getCompany().getName(),
                user.getRoles().stream().map(role -> role.getCode().name()).sorted().toList(),
                user.getCreatedAt()
        );
    }
}
