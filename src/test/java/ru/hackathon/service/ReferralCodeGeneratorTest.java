package ru.hackathon.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReferralCodeGeneratorTest {
    private final ReferralCodeGenerator generator = new ReferralCodeGenerator();

    @Test
    void generatesEightCharacterUppercaseAlphanumericCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String code = generator.generate();
            assertEquals(8, code.length());
            assertTrue(code.matches("^[A-Z0-9]{8}$"), "Unexpected code: " + code);
            codes.add(code);
        }
        assertTrue(codes.size() > 990);
    }
}
