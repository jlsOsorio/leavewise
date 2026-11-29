package org.altechego.leavewise.policy.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;

public class CarryOverExpiryValidator implements ConstraintValidator<ValidCarryOverExpiry, VacationPolicyRequest> {

    private static final String FIELD = "carryOverExpiryDate";
    private static final String WITHOUT_CARRY_OVER = "must be empty when carry-over is not allowed";
    private static final String NOT_AFTER_YEAR = "must be after the policy year";


    @Override
    public boolean isValid(VacationPolicyRequest request, ConstraintValidatorContext context) {
        var expiryDate = request.carryOverExpiryDate();
        if (expiryDate == null || request.carryOverAllowed() == null || request.year() == null) {
            return true;
        }

        if (!request.carryOverAllowed()) {
            return reject(context, WITHOUT_CARRY_OVER);
        }
        if (expiryDate.getYear() <= request.year()) {
            return reject(context, NOT_AFTER_YEAR);
        }
        return true;
    }


    private static boolean reject(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(FIELD).addConstraintViolation();
        return false;
    }
}
