package org.altechego.leavewise.policy.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.altechego.leavewise.policy.constants.VacationPolicyConstants;
import org.altechego.leavewise.policy.validation.ValidCarryOverExpiry;

@ValidCarryOverExpiry
public record VacationPolicyRequest(
        @NotNull @Min(VacationPolicyConstants.MIN_YEAR) Short year,
        @NotNull @Positive Integer annualDays,
        @NotNull Boolean carryOverAllowed,
        LocalDate carryOverExpiryDate) {}
