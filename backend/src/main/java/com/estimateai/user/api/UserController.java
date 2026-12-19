package com.estimateai.user.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.security.AuthenticatedUser;
import com.estimateai.user.dto.UserResponse;
import com.estimateai.user.mapper.UserMapper;
import com.estimateai.user.repository.UserAccountRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserAccountRepository users;
    private final UserMapper mapper;

    public UserController(UserAccountRepository users, UserMapper mapper) {
        this.users = users;
        this.mapper = mapper;
    }

    @GetMapping("/me")
    public ApiSuccessResponse<UserResponse> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        var user = users.findActiveByIdWithRoles(principal.getId()).orElseThrow();
        return ApiSuccessResponse.of(mapper.toResponse(user));
    }
}
