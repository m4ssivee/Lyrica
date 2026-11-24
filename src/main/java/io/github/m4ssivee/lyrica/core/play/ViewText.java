package io.github.m4ssivee.lyrica.core.play;

import java.util.Locale;

public final class ViewText {
    private ViewText() {
    }

    public static ViewText.Status status(PlaybackView v) {
        if (!v.demo() && v.player() != PlaybackView.PlayerState.NONE) {
            return switch (v.lyricsState()) {
                case SEARCHING -> ViewText.Status.SEARCHING;
                case NOT_FOUND, INSTRUMENTAL -> ViewText.Status.NO_LYRICS;
                case LINE_TIMED -> ViewText.Status.LINE_TIMED;
                case WORD_TIMED -> ViewText.Status.READY;
            };
        } else {
            return ViewText.Status.NO_PLAYER;
        }
    }

    public static String clock(long ms) {
        long s = Math.max(0L, ms) / 1000L;
        return s >= 3600L
            ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600L, s / 60L % 60L, s % 60L)
            : String.format(Locale.ROOT, "%d:%02d", s / 60L, s % 60L);
    }

    public static String offset(int offsetMs) {
        int later = -offsetMs;
        String abs = String.format(Locale.ROOT, "%.1f s", Math.abs(later) / 1000.0);
        return later > 0 ? "+" + abs : (later < 0 ? "-" + abs : abs);
    }

    public static float progress(long positionMs, long durationMs) {
        return durationMs <= 0L ? 0.0F : (float)Math.max(0.0, Math.min(1.0, (double)positionMs / durationMs));
    }

    public static String appName(String app) {
        if (app != null && !app.isBlank()) {
            String s = app.strip();
            s = s.substring(s.lastIndexOf(33) + 1);
            if (s.toLowerCase(Locale.ROOT).endsWith(".exe")) {
                s = s.substring(0, s.length() - 4);
            }

            int underscore = s.indexOf(95);
            if (underscore > 0) {
                s = s.substring(0, underscore);
            }

            s = s.substring(s.lastIndexOf(46) + 1);
            return !s.isEmpty() && !s.matches("[0-9A-Fa-f]{12,}") ? Character.toUpperCase(s.charAt(0)) + s.substring(1) : "";
        } else {
            return "";
        }
    }

    public enum Status {
        READY,
        NO_PLAYER,
        SEARCHING,
        NO_LYRICS,
        LINE_TIMED;
    }
}
