package io.github.m4ssivee.lyrica.core;

/** Restarts of a dead bridge reader: at most 3, 1 s, 2 s and 4 s apart; deaths older than 5 min are forgotten. */
public final class RestartBackoff {
    public static final int MAX_RESTARTS = 3;
    public static final long FIRST_MS = 1000L;
    public static final long FORGET_MS = 300000L;
    private int used;
    private long lastMs = Long.MIN_VALUE;

    /** Delay before the next restart, or -1 when no restart is left. */
    public synchronized long next(long nowMs) {
        if (this.lastMs != Long.MIN_VALUE && nowMs - this.lastMs > FORGET_MS) {
            this.used = 0;
        }
        this.lastMs = nowMs;
        if (this.used >= MAX_RESTARTS) {
            return -1L;
        }
        return FIRST_MS << this.used++;
    }
}
