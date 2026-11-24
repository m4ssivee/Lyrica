package io.github.m4ssivee.lyrica.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class TimingAlign {
    private static final long TOLERANCE_MS = 450L;
    private static final long MAX_SHIFT_MS = 20000L;

    private TimingAlign() {
    }

    public static Lyrics align(Lyrics base, Lyrics timed) {
        if (base != null && timed != null && !base.isEmpty() && !timed.isEmpty()) {
            List<Long> offsets = new ArrayList<>();
            int timedLines = 0;

            for (Lyrics.Line t : timed.lines()) {
                if (!t.isBlank()) {
                    timedLines++;
                    String key = normalise(t.text());
                    if (key.length() >= 4) {
                        for (Lyrics.Line b : base.lines()) {
                            if (!b.isBlank() && sameLine(normalise(b.text()), key)) {
                                long offset = b.timeMs() - t.timeMs();
                                if (Math.abs(offset) <= 20000L) {
                                    offsets.add(offset);
                                }
                            }
                        }
                    }
                }
            }

            if (offsets.isEmpty()) {
                return Lyrics.EMPTY;
            }

            Collections.sort(offsets);
            int bestCount = 0;
            int bestFrom = 0;
            int j = 0;

            for (int i = 0; i < offsets.size(); i++) {
                while (offsets.get(i) - offsets.get(j) > 450L) {
                    j++;
                }

                if (i - j + 1 > bestCount) {
                    bestCount = i - j + 1;
                    bestFrom = j;
                }
            }

            int needed = Math.max(3, (int)Math.ceil(timedLines * 0.3));
            if (bestCount < needed) {
                return Lyrics.EMPTY;
            }

            long shift = offsets.get(bestFrom + bestCount / 2);
            return shift == 0L ? timed : shifted(timed, shift);
        } else {
            return Lyrics.EMPTY;
        }
    }

    static boolean sameLine(String a, String b) {
        if (a.equals(b)) {
            return true;
        }

        int shorter = Math.min(a.length(), b.length());
        int longer = Math.max(a.length(), b.length());
        return shorter >= 8 && shorter >= longer * 0.7 && (a.contains(b) || b.contains(a));
    }

    static Lyrics shifted(Lyrics lyrics, long shift) {
        List<Lyrics.Line> out = new ArrayList<>(lyrics.lines().size());

        for (Lyrics.Line l : lyrics.lines()) {
            long[] ws = null;
            long[] we = null;
            if (l.hasWordTiming()) {
                ws = (long[])l.wordStartMs().clone();
                we = (long[])l.wordEndMs().clone();

                for (int i = 0; i < ws.length; i++) {
                    ws[i] = Math.max(0L, ws[i] + shift);
                    we[i] = Math.max(0L, we[i] + shift);
                }
            }

            out.add(new Lyrics.Line(Math.max(0L, l.timeMs() + shift), l.text(), ws, we, l.wordEndReal()));
        }

        return new Lyrics(out, lyrics.isInstrumental());
    }

    static String normalise(String text) {
        StringBuilder b = new StringBuilder(text.length());

        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                b.append(c);
            }
        }

        return b.toString();
    }
}
