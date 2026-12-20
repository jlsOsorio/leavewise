package org.altechego.leavewise.user.service;

import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.user.dto.MeResponse;
import org.altechego.leavewise.user.dto.PasswordResetRequest;
import org.altechego.leavewise.user.dto.UserCreateRequest;
import org.altechego.leavewise.user.dto.UserDetailsResponse;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.dto.UserRegistrationRequest;
import org.altechego.leavewise.user.dto.UserResponse;
import org.altechego.leavewise.user.dto.UserUpdateRequest;
import org.springframework.data.domain.Pageable;

public interface UserService {

    boolean createAdminIfAbsent(String email, String rawPassword, String name, Long companyId, Long locationId);

    UserResponse register(UserRegistrationRequest request);

    MeResponse findMe(Long userId);

    PageResponse<UserDetailsResponse> findAll(UserFilter filter, Pageable pageable);

    UserDetailsResponse findById(Long id);

    UserDetailsResponse create(UserCreateRequest request);

    UserDetailsResponse update(AuthenticatedUser actor, Long id, UserUpdateRequest request);

    void resetPassword(Long id, PasswordResetRequest request);

    void delete(AuthenticatedUser actor, Long id);
}
