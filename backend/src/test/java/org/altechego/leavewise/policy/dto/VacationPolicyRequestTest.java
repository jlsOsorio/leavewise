package org.altechego.leavewise.policy.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VacationPolicyRequestTest {

    private static final short YEAR = 2027;

    private static ValidatorFactory validatorFactory;
    private static Validator validator;


    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void validate_expiryInTheFollowingYear_shouldHaveNoViolations() {
        var request = new VacationPolicyRequest(YEAR, 22, true, LocalDate.of(2028, 4, 30));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void validate_carryOverWithoutExpiry_shouldHaveNoViolations() {
        assertThat(validator.validate(new VacationPolicyRequest(YEAR, 22, true, null))).isEmpty();
    }

    @Test
    void validate_expiryWithoutCarryOver_shouldRejectExpiry() {
        var request = new VacationPolicyRequest(YEAR, 22, false, LocalDate.of(2028, 4, 30));

        assertThat(violationMessages(request))
                .containsExactly("carryOverExpiryDate: must be empty when carry-over is not allowed");
    }

    @Test
    void validate_expiryWithinThePolicyYear_shouldRejectExpiry() {
        var request = new VacationPolicyRequest(YEAR, 22, true, LocalDate.of(2027, 12, 31));

        assertThat(violationMessages(request))
                .containsExactly("carryOverExpiryDate: must be after the policy year");
    }

    @Test
    void validate_year2020_shouldRejectYear() {
        assertThat(violatedPaths(new VacationPolicyRequest((short) 2020, 22, true, null))).containsExactly("year");
    }

    @Test
    void validate_zeroAnnualDays_shouldRejectAnnualDays() {
        assertThat(violatedPaths(new VacationPolicyRequest(YEAR, 0, true, null))).containsExactly("annualDays");
    }

    @Test
    void validate_missingFields_shouldRejectEachOne() {
        assertThat(violatedPaths(new VacationPolicyRequest(null, null, null, LocalDate.of(2028, 4, 30))))
                .containsExactlyInAnyOrder("year", "annualDays", "carryOverAllowed");
    }


    private static List<ConstraintViolation<VacationPolicyRequest>> violations(VacationPolicyRequest request) {
        return List.copyOf(validator.validate(request));
    }

    private static List<String> violationMessages(VacationPolicyRequest request) {
        return violations(request).stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .toList();
    }

    private static List<String> violatedPaths(VacationPolicyRequest request) {
        return violations(request).stream().map(violation -> violation.getPropertyPath().toString()).toList();
    }
}
