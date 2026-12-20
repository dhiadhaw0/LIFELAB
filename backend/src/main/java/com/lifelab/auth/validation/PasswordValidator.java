package com.lifelab.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return false;
        }
        int bytes = value.getBytes(StandardCharsets.UTF_8).length;
        if (value.length() < 10 || bytes > 72 || value.isBlank()) {
            return false;
        }
        boolean letter = value.codePoints().anyMatch(Character::isLetter);
        boolean other = value.codePoints().anyMatch(cp -> !Character.isLetter(cp) && !Character.isWhitespace(cp));
        return letter && other;
    }
}
