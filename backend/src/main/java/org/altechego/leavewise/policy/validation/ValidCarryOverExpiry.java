package org.altechego.leavewise.policy.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = CarryOverExpiryValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCarryOverExpiry {

    String message() default "invalid carry-over expiry date";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
