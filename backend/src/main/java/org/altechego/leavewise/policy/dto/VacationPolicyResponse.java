package org.altechego.leavewise.policy.dto;

import java.time.LocalDate;

public record VacationPolicyResponse(
        Long id,
        Long companyId,
        Short year,
        Integer annualDays,
        boolean carryOverAllowed,
        LocalDate carryOverExpiryDate) {}
