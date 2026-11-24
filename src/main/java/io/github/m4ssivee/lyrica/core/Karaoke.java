package io.github.m4ssivee.lyrica.core;

public final class Karaoke {
    private static final double FINISH_AT = 0.88;

    private Karaoke() {
    }

    public static double[] wordFills(String[] words, double lineProgress) {
        double[] fills = new double[words.length];
        if (words.length == 0) {
            return fills;
        }

        double p = Math.max(0.0, Math.min(1.0, lineProgress / 0.88));
        double total = 0.0;
        double[] weights = new double[words.length];

        for (int i = 0; i < words.length; i++) {
            weights[i] = Math.max(2, words[i].length() + 1);
            total += weights[i];
        }

        double cursor = 0.0;

        for (int i = 0; i < words.length; i++) {
            double start = cursor;
            cursor += weights[i];
            fills[i] = Math.max(0.0, Math.min(1.0, (p * total - start) / weights[i]));
        }

        return fills;
    }

    public static double lineProgress(long positionMs, long startMs, long endMs) {
        long length = Math.max(700L, endMs - startMs);
        return (double)(positionMs - startMs) / length;
    }

    public static double[] timedFills(Lyrics.Line line, String[] words, long positionMs) {
        if (line != null && line.hasWordTiming() && line.wordStartMs().length == words.length) {
            double[] fills = new double[words.length];

            for (int i = 0; i < words.length; i++) {
                long start = line.wordStartMs()[i];
                long length = Math.max(80L, line.wordEndMs()[i] - start);
                fills[i] = Math.max(0.0, Math.min(1.0, (double)(positionMs - start) / length));
            }

            return fills;
        } else {
            return null;
        }
    }

    public static double[] timedHolds(Lyrics.Line line, String[] words) {
        if (line != null && line.hasWordTiming() && line.wordStartMs().length == words.length) {
            double[] holds = new double[words.length];

            for (int i = 0; i < words.length; i++) {
                holds[i] = Math.max(0L, line.wordEndMs()[i] - line.wordStartMs()[i]);
            }

            return holds;
        } else {
            return null;
        }
    }
}
