package io.github.m4ssivee.lyrica.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LrcParser {
    private static final Pattern TIMESTAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
    private static final Pattern WORD = Pattern.compile("<(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?>");
    private static final long LAST_WORD_MAX_MS = 800L;
    private static final long LAST_WORD_MS = 500L;
    private static final Pattern OFFSET = Pattern.compile("^\\[offset:\\s*([+-]?\\d+)\\s*]", 2);

    private LrcParser() {
    }

    public static Lyrics parse(String lrc) {
        if (lrc != null && !lrc.isBlank()) {
            long offsetMs = 0L;
            List<Lyrics.Line> lines = new ArrayList<>();

            for (String raw : lrc.split("\\r?\\n")) {
                String line = raw.strip();
                if (!line.isEmpty()) {
                    Matcher offset = OFFSET.matcher(line);
                    if (offset.find()) {
                        offsetMs = Long.parseLong(offset.group(1));
                    } else {
                        Matcher m = TIMESTAMP.matcher(line);
                        List<Long> times = new ArrayList<>();

                        int textStart;
                        for (textStart = 0; m.find() && m.start() == textStart; textStart = m.end()) {
                            times.add(toMillis(m.group(1), m.group(2), m.group(3)));
                        }

                        if (!times.isEmpty()) {
                            String text = line.substring(textStart).strip();
                            Lyrics.Line timed = times.size() == 1 ? wordTimed(times.get(0), text) : null;
                            if (timed != null) {
                                lines.add(timed);
                            } else {
                                text = WORD.matcher(text).replaceAll(" ").strip().replaceAll("\\s+", " ");

                                for (long t : times) {
                                    lines.add(new Lyrics.Line(t, text));
                                }
                            }
                        }
                    }
                }
            }

            if (lines.isEmpty()) {
                return Lyrics.EMPTY;
            }

            long shift = offsetMs;
            List<Lyrics.Line> shifted = new ArrayList<>(lines.size());

            for (Lyrics.Line l : lines) {
                shifted.add(
                    l.hasWordTiming()
                        ? new Lyrics.Line(
                            Math.max(0L, l.timeMs() - shift), l.text(), shift(l.wordStartMs(), shift), shift(l.wordEndMs(), shift), l.wordEndReal()
                        )
                        : new Lyrics.Line(Math.max(0L, l.timeMs() - shift), l.text())
                );
            }

            shifted.sort(Comparator.comparingLong(Lyrics.Line::timeMs));
            return new Lyrics(shifted, false);
        } else {
            return Lyrics.EMPTY;
        }
    }

    private static Lyrics.Line wordTimed(long lineMs, String text) {
        Matcher m = WORD.matcher(text);
        List<Long> tags = new ArrayList<>();
        List<String> segs = new ArrayList<>();
        int from = 0;
        String before = null;

        while (m.find()) {
            String seg = text.substring(from, m.start()).strip();
            if (tags.isEmpty()) {
                before = seg;
            } else {
                segs.add(seg);
            }

            tags.add(toMillis(m.group(1), m.group(2), m.group(3)));
            from = m.end();
        }

        if (tags.isEmpty()) {
            return null;
        }

        segs.add(text.substring(from).strip());
        if (before != null && !before.isEmpty()) {
            return null;
        }

        List<String> words = new ArrayList<>();
        List<long[]> spans = new ArrayList<>();

        for (int k = 0; k < tags.size(); k++) {
            String seg = segs.get(k);
            if (!seg.isEmpty()) {
                long at = tags.get(k);
                boolean hasNext = k + 1 < tags.size();
                long next = hasNext ? tags.get(k + 1) : -1L;
                boolean closing = hasNext && segs.get(k + 1).isEmpty();
                String[] parts = seg.split("\\s+");

                for (int p = 0; p < parts.length; p++) {
                    words.add(parts[p]);
                    if (!hasNext) {
                        spans.add(new long[]{at, -1L, 0L, 0L});
                    } else {
                        boolean single = parts.length == 1;
                        spans.add(
                            new long[]{
                                at + (next - at) * p / parts.length, at + (next - at) * (p + 1) / parts.length, single && closing ? 1L : 0L, single ? 1L : 0L
                            }
                        );
                    }
                }
            }
        }

        if (words.isEmpty()) {
            return null;
        }

        List<Long> closed = new ArrayList<>();

        for (long[] sp : spans) {
            if (sp[3] == 1L) {
                closed.add(sp[1] - sp[0]);
            }
        }

        long open = 500L;
        if (!closed.isEmpty()) {
            long[] r = closed.stream().mapToLong(Long::longValue).sorted().toArray();
            long median = r.length % 2 == 1 ? r[r.length / 2] : Math.round((r[r.length / 2 - 1] + r[r.length / 2]) / 2.0);
            open = Math.min(800L, median);
        }

        long[] s = new long[words.size()];
        long[] e = new long[words.size()];
        boolean[] ok = new boolean[words.size()];
        boolean allReal = true;

        for (int i = 0; i < s.length; i++) {
            long[] sp = spans.get(i);
            s[i] = sp[0];
            e[i] = sp[1] < 0L ? sp[0] + open : sp[1];
            ok[i] = sp[2] == 1L;
            allReal &= ok[i];
        }

        return new Lyrics.Line(lineMs, String.join(" ", words), s, e, allReal ? null : ok);
    }

    private static long[] shift(long[] times, long shift) {
        long[] out = new long[times.length];

        for (int i = 0; i < times.length; i++) {
            out[i] = Math.max(0L, times[i] - shift);
        }

        return out;
    }

    private static long toMillis(String min, String sec, String frac) {
        long minutes = Long.parseLong(min);
        long seconds = Long.parseLong(sec);
        long millis = 0L;
        if (frac != null) {
            String padded = (frac + "00").substring(0, 3);
            millis = Long.parseLong(padded);
        }

        return minutes * 60000L + seconds * 1000L + millis;
    }
}
