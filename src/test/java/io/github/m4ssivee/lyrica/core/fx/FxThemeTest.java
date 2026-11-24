package io.github.m4ssivee.lyrica.core.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class FxThemeTest {
    @Test
    void englishWords() {
        assertEquals(FxTheme.LOVE, FxTheme.of("love"));
        assertNull(FxTheme.of("don't"));
        assertNull(FxTheme.of("dark"));
    }

    @Test
    void turkishWords() {
        assertEquals(FxTheme.LOVE, FxTheme.of("aşkım", true));
        assertNull(FxTheme.of("dolar", true));
        assertNull(FxTheme.of("dolar"));
    }
}
