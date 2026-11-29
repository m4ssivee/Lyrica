package io.github.m4ssivee.lyrica.core;

/**
 * Watches the bridge's output: Error lines for 3 s, or no line at all for 5 s, clear the shown
 * track; 10 s of silence means the helper hangs and is restarted.
 */
public final class BridgeHealth {
    public static final long ERROR_CLEAR_MS = 3000L;
    public static final long SILENT_CLEAR_MS = 5000L;
    public static final long SILENT_RESTART_MS = 10000L;
    private volatile long lastLineMs = -1L;
    private volatile long errorSinceMs = -1L;

    public synchronized void started(long nowMs) {
        this.lastLineMs = nowMs;
        this.errorSinceMs = -1L;
    }

    public synchronized void line(BridgeParser.Kind kind, long nowMs) {
        this.lastLineMs = nowMs;
        if (kind == BridgeParser.Kind.ERROR) {
            if (this.errorSinceMs < 0L) {
                this.errorSinceMs = nowMs;
            }
        } else if (kind == BridgeParser.Kind.TRACK || kind == BridgeParser.Kind.NONE) {
            this.errorSinceMs = -1L;
        }
    }

    /** The track on screen is no longer backed by the bridge. */
    public boolean clearTrack(long nowMs) {
        long err = this.errorSinceMs;
        long last = this.lastLineMs;
        return err >= 0L && nowMs - err >= ERROR_CLEAR_MS || last >= 0L && nowMs - last >= SILENT_CLEAR_MS;
    }

    public boolean restartDue(long nowMs) {
        long last = this.lastLineMs;
        return last >= 0L && nowMs - last >= SILENT_RESTART_MS;
    }
}
