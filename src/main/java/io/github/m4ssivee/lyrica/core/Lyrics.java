package io.github.m4ssivee.lyrica.core;

import java.util.List;

public final class Lyrics {
    public static final Lyrics EMPTY = new Lyrics(List.of(), false);
    public static final Lyrics INSTRUMENTAL = new Lyrics(List.of(), true);
    private final List<Lyrics.Line> lines;
    private final boolean instrumental;

    public boolean hasWordTiming() {
        for (Lyrics.Line l : this.lines) {
            if (l.hasWordTiming()) {
                return true;
            }
        }

        return false;
    }

    public Lyrics.Line lineStartingAt(long timeMs) {
        int i = this.indexAt(timeMs);
        return i >= 0 && this.lines.get(i).timeMs() == timeMs ? this.lines.get(i) : null;
    }

    public Lyrics(List<Lyrics.Line> lines, boolean instrumental) {
        this.lines = List.copyOf(lines);
        this.instrumental = instrumental;
    }

    public List<Lyrics.Line> lines() {
        return this.lines;
    }

    public boolean isInstrumental() {
        return this.instrumental;
    }

    public boolean isEmpty() {
        return this.lines.isEmpty();
    }

    public int indexAt(long positionMs) {
        int lo = 0;
        int hi = this.lines.size() - 1;
        int found = -1;

        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (this.lines.get(mid).timeMs() <= positionMs) {
                found = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }

        return found;
    }

    public String textAt(int index) {
        return index >= 0 && index < this.lines.size() ? this.lines.get(index).text() : "";
    }

    public String nextTextAfter(int index) {
        for (int i = Math.max(0, index + 1); i < this.lines.size(); i++) {
            if (!this.lines.get(i).isBlank()) {
                return this.lines.get(i).text();
            }
        }

        return "";
    }

    public String previousTextBefore(int index) {
        for (int i = Math.min(index - 1, this.lines.size() - 1); i >= 0; i--) {
            if (!this.lines.get(i).isBlank()) {
                return this.lines.get(i).text();
            }
        }

        return "";
    }

    public record Line(long timeMs, String text, long[] wordStartMs, long[] wordEndMs, boolean[] wordEndReal) {
        public Line(long timeMs, String text) {
            this(timeMs, text, null, null, null);
        }

        public Line(long timeMs, String text, long[] wordStartMs, long[] wordEndMs) {
            this(timeMs, text, wordStartMs, wordEndMs, null);
        }

        public boolean endReal(int i) {
            return this.wordEndReal == null || i < 0 || i >= this.wordEndReal.length || this.wordEndReal[i];
        }

        public boolean isBlank() {
            return this.text == null || this.text.isBlank();
        }

        public boolean hasWordTiming() {
            return this.wordStartMs != null && this.wordEndMs != null && this.wordStartMs.length == this.wordEndMs.length && this.wordStartMs.length > 0;
        }
    }
}
