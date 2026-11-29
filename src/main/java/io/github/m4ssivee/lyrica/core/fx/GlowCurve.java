package io.github.m4ssivee.lyrica.core.fx;

/** Strength (0..1) of the block glow behind the sung word. */
public final class GlowCurve {
    public static final float PEAK = 0.6F;
    public static final long TAIL_MS = 250L;

    private GlowCurve() {
    }

    /**
     * fill = the word's fill (0..1); msSinceFull = how long ago it reached 1 (negative = not yet).
     * Rises over the first half of the word, holds, then eases out over TAIL_MS after it.
     */
    public static float strength(double fill, long msSinceFull) {
        if (Double.isNaN(fill) || fill <= 0.0) {
            return 0.0F;
        }
        if (fill < 1.0) {
            return fill >= 0.5 ? 1.0F : (float)Math.sqrt(Math.sin(Math.PI * fill));
        }
        if (msSinceFull < 0L || msSinceFull >= TAIL_MS) {
            return 0.0F;
        }
        float t = 1.0F - (float)msSinceFull / TAIL_MS;
        return t * t;
    }
}
