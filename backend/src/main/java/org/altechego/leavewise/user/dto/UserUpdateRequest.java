package org.altechego.leavewise.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.user.constants.UserConstants;
import org.altechego.leavewise.user.validation.ValidNif;

public record UserUpdateRequest(
        @NotBlank @Size(max = UserConstants.NAME_MAX_LENGTH) String name,
        @NotBlank @Email @Size(max = UserConstants.EMAIL_MAX_LENGTH) String email,
        @ValidNif String nif,
        @Size(max = UserConstants.CONTACT_MAX_LENGTH) String contact,
        @NotNull Role role,
        @NotNull Long companyId,
        @NotNull Long companyLocationId,
        @NotNull Boolean isActive) {

    @Override
    public String toString() {
        return "UserUpdateRequest[role=%s, companyId=%s, companyLocationId=%s, isActive=%s]"
                .formatted(role, companyId, companyLocationId, isActive);
    }
}
