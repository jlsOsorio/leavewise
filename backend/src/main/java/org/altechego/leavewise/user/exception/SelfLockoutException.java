package org.altechego.leavewise.user.exception;

import org.altechego.leavewise.common.exception.ApiException;
import org.altechego.leavewise.common.exception.ErrorCode;

public class SelfLockoutException extends ApiException {

    public SelfLockoutException() {
        super(ErrorCode.SELF_LOCKOUT, "You cannot delete or deactivate your own account");
    }
}
