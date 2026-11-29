package org.altechego.leavewise.policy.exception;

import org.altechego.leavewise.common.exception.ApiException;
import org.altechego.leavewise.common.exception.ErrorCode;

public class DuplicateVacationPolicyException extends ApiException {

    public DuplicateVacationPolicyException() {
        super(ErrorCode.DUPLICATE, "The company already has a vacation policy for this year");
    }
}
