package org.altechego.leavewise.user.dto;

import org.altechego.leavewise.common.security.Role;

public record UserFilter(String q, Long companyId, Role role, Boolean active) {

    public UserFilter {
        q = q == null || q.isBlank() ? null : q.trim();
    }
}
