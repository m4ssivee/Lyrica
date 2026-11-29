package io.github.m4ssivee.lyrica.core.fx;

/**
 * Steps effects down only when the game really struggles: frames slower than 40 ms (under 25 fps)
 * for 2 s in a row. A 30 fps cap or vsync never cuts effects, and they are at most halved.
 */
public final class IntensityGate {
    public static final float SLOW_MS = 40.0F;
    public static final float FAST_MS = 35.0F;
    public static final long SUSTAIN_MS = 2000L;
    private int step;
    private long slowSinceMs = -1L;
    private long fastSinceMs = -1L;

    public int step(float avgFrameMs, long nowMs) {
        float ms = !Float.isNaN(avgFrameMs) && !(avgFrameMs <= 0.0F) ? avgFrameMs : 16.0F;
        if (ms > SLOW_MS) {
            this.fastSinceMs = -1L;
            if (this.slowSinceMs < 0L) {
                this.slowSinceMs = nowMs;
            }
            if (nowMs - this.slowSinceMs >= SUSTAIN_MS) {
                this.step = 1;
            }
        } else {
            this.slowSinceMs = -1L;
            if (ms < FAST_MS) {
                if (this.fastSinceMs < 0L) {
                    this.fastSinceMs = nowMs;
                }
                if (nowMs - this.fastSinceMs >= SUSTAIN_MS) {
                    this.step = 0;
                }
            } else {
                this.fastSinceMs = -1L;
            }
        }

        return this.step;
    }
}
