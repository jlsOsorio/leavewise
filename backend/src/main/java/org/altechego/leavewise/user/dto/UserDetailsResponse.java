package org.altechego.leavewise.user.dto;

import java.time.Instant;

import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.company.dto.CompanyResponse;
import org.altechego.leavewise.location.dto.LocationSummaryResponse;

public record UserDetailsResponse(
        Long id,
        String name,
        String email,
        String nif,
        String contact,
        Role role,
        boolean isActive,
        CompanyResponse company,
        LocationSummaryResponse companyLocation,
        Instant createdAt) {

    @Override
    public String toString() {
        return "UserDetailsResponse[id=%s, role=%s, isActive=%s]".formatted(id, role, isActive);
    }
}
