package io.github.m4ssivee.lyrica.core.play;

public final class TapSync {
    public static final long REACH_MS = 2000L;
    public static final int LIMIT_MS = 5000;

    private TapSync() {
    }

    public static int offsetFor(long positionMsRaw, long[] lineStartsMs, int currentOffsetMs) {
        if (lineStartsMs != null && lineStartsMs.length != 0) {
            long shown = positionMsRaw + currentOffsetMs;
            long best = 0L;
            long bestDistance = Long.MAX_VALUE;

            for (long start : lineStartsMs) {
                long d = Math.abs(shown - start);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = start;
                }
            }

            return bestDistance > 2000L ? currentOffsetMs : Math.clamp(best - positionMsRaw, -5000, 5000);
        } else {
            return currentOffsetMs;
        }
    }
}
