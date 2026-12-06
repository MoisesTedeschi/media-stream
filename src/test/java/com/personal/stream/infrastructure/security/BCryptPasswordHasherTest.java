package com.personal.stream.infrastructure.security;

import com.personal.stream.domain.port.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BCryptPasswordHasherTest {

    private final PasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void hashAndMatchRoundTrip() {
        String hash = hasher.hash("s3cret");
        assertNotEquals("s3cret", hash);
        assertTrue(hasher.matches("s3cret", hash));
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        String hash = hasher.hash("correct-horse");
        assertFalse(hasher.matches("wrong", hash));
    }

    @Test
    void samePasswordProducesDifferentHash() {
        String a = hasher.hash("same");
        String b = hasher.hash("same");
        assertNotEquals(a, b);
        assertTrue(hasher.matches("same", a));
        assertTrue(hasher.matches("same", b));
    }

    @Test
    void malformedHashDoesNotThrow() {
        assertFalse(hasher.matches("anything", "not-a-bcrypt-hash"));
        assertFalse(hasher.matches("anything", null));
    }
}
