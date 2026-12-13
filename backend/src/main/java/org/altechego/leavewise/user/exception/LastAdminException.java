package org.altechego.leavewise.user.exception;

import org.altechego.leavewise.common.exception.ApiException;
import org.altechego.leavewise.common.exception.ErrorCode;

public class LastAdminException extends ApiException {

    public LastAdminException() {
        super(ErrorCode.LAST_ADMIN, "At least one active admin must remain");
    }
}
