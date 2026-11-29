package io.github.m4ssivee.lyrica.core.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IntensityGateTest {
    /** Feeds the gate frame by frame at a fixed frame time; returns the last step. */
    private static int run(IntensityGate g, float frameMs, long forMs, long[] clock) {
        int step = 0;
        long end = clock[0] + forMs;
        while (clock[0] < end) {
            clock[0] += (long)frameMs;
            step = g.step(frameMs, clock[0]);
        }
        return step;
    }

    @Test
    void aThirtyFpsCapNeverCutsEffects() {
        IntensityGate g = new IntensityGate();
        long[] clock = {0L};
        assertEquals(0, run(g, 33.3F, 60_000L, clock));
    }

    @Test
    void vsyncOnASlowMonitorNeverCutsEffects() {
        IntensityGate g = new IntensityGate();
        long[] clock = {0L};
        assertEquals(0, run(g, 1000.0F / 24.0F - 2.0F, 60_000L, clock)); // 26 fps
        assertEquals(0, run(g, 39.9F, 60_000L, clock));
    }

    @Test
    void aShortHitchDoesNotCutEffects() {
        IntensityGate g = new IntensityGate();
        long[] clock = {0L};
        run(g, 16.0F, 1000L, clock);
        assertEquals(0, run(g, 60.0F, 1900L, clock));
        assertEquals(0, run(g, 16.0F, 100L, clock));
        assertEquals(0, run(g, 60.0F, 1900L, clock));
    }

    @Test
    void slowerThanTwentyFiveFpsForTwoSecondsHalvesButNeverZeroes() {
        IntensityGate g = new IntensityGate();
        long[] clock = {0L};
        assertEquals(1, run(g, 60.0F, 2100L, clock));
        assertEquals(1, run(g, 200.0F, 30_000L, clock));
        assertEquals(0.5F, Intensity.of(100, 1, 0).glow(), 1e-6);
    }

    @Test
    void recoversAfterTwoFastSeconds() {
        IntensityGate g = new IntensityGate();
        long[] clock = {0L};
        run(g, 60.0F, 2100L, clock);
        assertEquals(1, run(g, 20.0F, 1500L, clock));
        assertEquals(0, run(g, 20.0F, 700L, clock));
    }
}
