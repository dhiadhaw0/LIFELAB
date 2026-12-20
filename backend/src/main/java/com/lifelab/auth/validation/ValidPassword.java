package com.lifelab.auth.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Password policy: 10-72 bytes (BCrypt ignores everything after 72 bytes, so longer input would give
 * a false sense of security), not blank, containing a letter and a digit or symbol.
 */
@Documented
@Constraint(validatedBy = PasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {
    String message() default "Password must be 10-72 characters and include a letter and a number or symbol";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
