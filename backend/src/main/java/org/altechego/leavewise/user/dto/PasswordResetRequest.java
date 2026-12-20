package org.altechego.leavewise.user.dto;

import jakarta.validation.constraints.NotBlank;
import org.altechego.leavewise.user.validation.ValidPassword;

public record PasswordResetRequest(@NotBlank @ValidPassword String newPassword) {

    @Override
    public String toString() {
        return "PasswordResetRequest[newPassword=***]";
    }
}
