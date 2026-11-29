package io.github.m4ssivee.lyrica.core.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GlowCurveTest {
    @Test
    void risesThenHoldsWhileTheWordIsSung() {
        assertEquals(0.0F, GlowCurve.strength(0.0, -1L), 1e-6);
        assertTrue(GlowCurve.strength(0.2, -1L) > 0.7F);
        assertEquals(1.0F, GlowCurve.strength(0.6, -1L), 1e-6);
        assertEquals(1.0F, GlowCurve.strength(0.99, -1L), 1e-6);
    }

    @Test
    void fadesOutOverAShortTailAfterTheWord() {
        assertEquals(1.0F, GlowCurve.strength(1.0, 0L), 1e-6);
        float mid = GlowCurve.strength(1.0, 125L);
        assertTrue(mid > 0.0F && mid < 0.5F, "ease-out, was " + mid);
        assertEquals(0.0F, GlowCurve.strength(1.0, GlowCurve.TAIL_MS), 1e-6);
        assertEquals(0.0F, GlowCurve.strength(1.0, -1L), 1e-6);
    }

    @Test
    void peakIsClearlyVisible() {
        assertTrue(GlowCurve.PEAK >= 0.6F);
    }
}
