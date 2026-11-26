package me.doli.smptools.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParsingTest {

    @Test
    void versionBefore() {
        assertTrue(Compat.versionBefore("1.21", 1, 21, 2));
        assertTrue(Compat.versionBefore("1.21.1", 1, 21, 2));
        assertFalse(Compat.versionBefore("1.21.2", 1, 21, 2));
        assertFalse(Compat.versionBefore("1.21.11", 1, 21, 2));
        assertFalse(Compat.versionBefore("26.1", 1, 21, 2));
        assertFalse(Compat.versionBefore("26.3.1", 1, 21, 2));
    }

    @Test
    void parseDuration() {
        assertEquals(60, Text.parseDuration("1m", -1));
        assertEquals(30, Text.parseDuration("30s", -1));
        assertEquals(5400, Text.parseDuration("1h30m", -1));
        assertEquals(90, Text.parseDuration("90", -1));
        assertEquals(-1, Text.parseDuration("abc", -1));
        assertEquals(-1, Text.parseDuration(null, -1));
    }
}
