package org.altechego.leavewise.policy.exception;

import org.altechego.leavewise.common.exception.ApiException;
import org.altechego.leavewise.common.exception.ErrorCode;

public class VacationPolicyNotFoundException extends ApiException {

    public VacationPolicyNotFoundException(Long id) {
        super(ErrorCode.NOT_FOUND, "Vacation policy %d not found".formatted(id));
    }
}
