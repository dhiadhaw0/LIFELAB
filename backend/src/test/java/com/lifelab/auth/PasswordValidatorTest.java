package com.lifelab.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelab.auth.validation.PasswordValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"correct-horse-9", "Tr0ub4dor&3xyz", "mot de passe long 1", "pässwörd-123456"})
    void acceptsStrongEnoughPasswords(String p) {
        assertThat(validator.isValid(p, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short1!", "onlyletterslong", "1234567890123", "          ", "letters and spaces only"})
    void rejectsWeakPasswords(String p) {
        assertThat(validator.isValid(p, null)).isFalse();
    }

    @Test
    void rejectsNullAndPasswordsBcryptWouldTruncate() {
        assertThat(validator.isValid(null, null)).isFalse();
        assertThat(validator.isValid("a1".repeat(37), null)).isFalse(); // 74 bytes > 72
        assertThat(validator.isValid("a1".repeat(36), null)).isTrue();  // exactly 72 bytes
    }
}
