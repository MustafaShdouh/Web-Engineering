package edu.se432.lrs.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordsTest {

    private static final String RAW = "Passw0rd!";

    @Test
    void hashIsBcryptWithCost12AndNotTheRawPassword() {
        String hash = Passwords.hash(RAW);
        assertNotEquals(RAW, hash);
        assertTrue(hash.startsWith("$2"), hash);
        assertTrue(hash.split("\\$")[2].equals("12"), hash);
    }

    @Test
    void verifyAcceptsOnlyTheRightPassword() {
        String hash = Passwords.hash(RAW);
        assertTrue(Passwords.verify(RAW, hash));
        assertFalse(Passwords.verify("passw0rd!", hash));
        assertFalse(Passwords.verify("", hash));
        assertFalse(Passwords.verify(null, hash));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "not a hash", "$2a$12$short", "$9z$12$abcdefghijklmnopqrstuuabcdefghijklmnopqrstuuabcdefghijklm"})
    void malformedHashIsFalseNotAnException(String hash) {
        assertFalse(Passwords.verify(RAW, hash));
    }

    /** 72 characters are allowed by the form but are more than BCrypt reads by itself. */
    @Test
    void longestPasswordsWorkAndEveryCharacterCounts() {
        String ascii = "a1".repeat(36);
        assertTrue(Passwords.verify(ascii, Passwords.hash(ascii)));
        assertFalse(Passwords.verify(ascii.substring(0, 71) + "2", Passwords.hash(ascii)));

        String arabic = "كلمة1".repeat(14);
        assertTrue(Passwords.verify(arabic, Passwords.hash(arabic)));
    }
}
