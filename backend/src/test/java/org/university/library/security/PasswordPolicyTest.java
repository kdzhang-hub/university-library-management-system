package org.university.library.security;

import org.junit.jupiter.api.Test;
import org.university.library.common.BizException;
import org.university.library.utils.PasswordPolicy;

import static org.junit.jupiter.api.Assertions.*;

class PasswordPolicyTest {
    @Test
    void generatedPasswordMeetsPolicyAndIsNotRepeated() {
        String first = PasswordPolicy.generateTemporaryPassword();
        String second = PasswordPolicy.generateTemporaryPassword();
        assertDoesNotThrow(() -> PasswordPolicy.validate(first));
        assertEquals(16, first.length());
        assertNotEquals(first, second);
    }

    @Test
    void rejectsShortOrIncompletePassword() {
        assertThrows(BizException.class, () -> PasswordPolicy.validate("Abc@123"));
        assertThrows(BizException.class, () -> PasswordPolicy.validate("abcdefghijkl"));
    }
}