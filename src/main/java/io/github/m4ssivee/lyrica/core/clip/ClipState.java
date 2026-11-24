package io.github.m4ssivee.lyrica.core.clip;

public final class ClipState {
    public static final long COUNTDOWN_MS = 3000L;
    private boolean on;
    private boolean counting;
    private long startMs;

    public boolean on() {
        return this.on;
    }

    public boolean toggle(long nowMs, boolean countdown) {
        if (this.on) {
            this.stop();
            return false;
        } else {
            this.on = true;
            this.counting = countdown;
            this.startMs = nowMs;
            return true;
        }
    }

    public void stop() {
        this.on = false;
        this.counting = false;
    }

    public int phase(long nowMs) {
        if (!this.on) {
            return 0;
        } else {
            return this.counting && nowMs - this.startMs < 3000L ? 1 : 2;
        }
    }

    public long sinceStart(long nowMs) {
        return this.on ? Math.max(0L, nowMs - this.startMs) : 0L;
    }

    public int hidden(int hideMask, long nowMs) {
        return this.phase(nowMs) == 2 ? hideMask : 0;
    }

    public float intensityOverride(boolean max, long nowMs) {
        return max && this.phase(nowMs) == 2 ? 1.0F : -1.0F;
    }
}
