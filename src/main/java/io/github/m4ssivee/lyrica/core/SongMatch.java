package io.github.m4ssivee.lyrica.core;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class SongMatch {
    private SongMatch() {
    }

    static String norm(String s) {
        if (s == null) {
            return "";
        }

        String t = s.toLowerCase(Locale.ROOT).replace('ı', 'i').replace('ß', 's');
        t = Normalizer.normalize(t, Form.NFD).replaceAll("\\p{M}+", "");
        return t.replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private static Set<String> tokens(String s) {
        String n = norm(s);
        Set<String> out = new HashSet<>();
        if (!n.isEmpty()) {
            for (String t : n.split(" ")) {
                out.add(t);
            }
        }

        return out;
    }

    static double similarity(String a, String b) {
        String na = norm(a);
        String nb = norm(b);
        if (!na.isEmpty() && !nb.isEmpty()) {
            if (na.equals(nb)) {
                return 1.0;
            }

            if (na.replace(" ", "").equals(nb.replace(" ", ""))) {
                return 0.98;
            }

            Set<String> ta = tokens(a);
            Set<String> tb = tokens(b);
            int common = 0;

            for (String t : ta) {
                if (tb.contains(t)) {
                    common++;
                }
            }

            double jaccard = (double)common / (ta.size() + tb.size() - common);
            double containment = (double)common / Math.min(ta.size(), tb.size());
            return Math.max(jaccard, containment * 0.8);
        } else {
            return 0.0;
        }
    }

    static List<String> titleVariants(String title) {
        Set<String> out = new LinkedHashSet<>();
        if (title != null && !title.isBlank()) {
            out.add(title.strip());
            String cleaned = LrcLibClient.cleanTitle(title);
            out.add(cleaned);
            out.add(cleaned.split("\\s+[-–—]\\s+")[0].strip());
            out.add(cleaned.split("\\s*[(\\[]")[0].strip());
            out.add(cleaned.replaceAll("(?i)\\s*(feat\\.?|ft\\.?|featuring)\\s.*$", "").strip());
            List<String> list = new ArrayList<>();

            for (String s : out) {
                if (!s.isBlank()) {
                    list.add(s);
                }
            }

            return list;
        } else {
            return new ArrayList<>();
        }
    }

    static List<String> artistVariants(String artist) {
        Set<String> out = new LinkedHashSet<>();
        if (artist != null && !artist.isBlank()) {
            out.add(artist.strip());

            for (String part : artist.split("(?i)\\s*(,|&|;|/|\\sfeat\\.?\\s|\\sft\\.?\\s|\\sx\\s|\\svs\\.?\\s)\\s*")) {
                if (!part.isBlank()) {
                    out.add(part.strip());
                }
            }

            return new ArrayList<>(out);
        } else {
            return new ArrayList<>();
        }
    }

    static double bestTitle(List<String> mine, String theirs) {
        double best = 0.0;

        for (String m : mine) {
            best = Math.max(best, similarity(m, theirs));
        }

        return best;
    }

    static double bestArtist(List<String> mine, String theirs) {
        if (mine.isEmpty()) {
            return 0.6;
        }

        if (theirs != null && !theirs.isBlank()) {
            double best = 0.0;
            List<String> theirList = artistVariants(theirs);

            for (String m : mine) {
                for (String t : theirList) {
                    best = Math.max(best, similarity(m, t));
                }
            }

            return best;
        } else {
            return 0.4;
        }
    }

    static double score(double title, double artist, double diffSec, boolean durationKnown) {
        double s = title * 1.3 + artist;
        if (durationKnown) {
            if (diffSec <= 2.5) {
                s += 0.3;
            } else if (diffSec <= 6.0) {
                s += 0.1;
            } else if (diffSec <= 12.0) {
                s -= 0.25;
            } else if (diffSec <= 25.0) {
                s -= 0.7;
            } else {
                s -= 5.0;
            }
        }

        return s;
    }

    static boolean acceptable(double title, double artist) {
        return title >= 0.8 && artist >= 0.5;
    }

    /** Words that mark a different recording of the same song. Turkish spellings fold onto the English ones. */
    private static final String[][] VERSION_WORDS = {
        {"live", "live"}, {"canli", "live"}, {"acoustic", "acoustic"}, {"akustik", "acoustic"}, {"remix", "remix"}, {"rmx", "remix"},
        {"slowed", "slowed"}, {"sped", "sped"}, {"nightcore", "nightcore"}, {"instrumental", "instrumental"}, {"karaoke", "karaoke"},
        {"cover", "cover"}, {"unplugged", "unplugged"}, {"demo", "demo"}
    };

    private static Set<String> versionWords(String s) {
        Set<String> out = new HashSet<>();
        for (String t : norm(s).split(" ")) {
            for (String[] v : VERSION_WORDS) {
                if (v[0].equals(t)) {
                    out.add(v[1]);
                }
            }
        }

        return out;
    }

    /**
     * What we are looking for, and the rules a database record must pass to be accepted:
     * the title must be close, and when a duration is known the record must lie within the tolerance.
     */
    static final class Target {
        static final double TOLERANCE_SEC = 4.0;
        static final double BROWSER_TOLERANCE_SEC = 8.0;
        /** A browser that reports less than this is most likely showing an ad, not the song. */
        static final long BROWSER_MIN_DURATION_SEC = 60L;
        final List<String> titles;
        final List<String> artists;
        final long durationSec;
        final double toleranceSec;
        final boolean artistUncertain;
        private final Set<String> wanted;

        Target(TitleCleaner.Cleaned c, boolean browser, long durationSec) {
            Set<String> t = new LinkedHashSet<>();
            t.add(c.title());
            t.add(c.core());
            t.addAll(titleVariants(c.title()));
            this.titles = new ArrayList<>(t);
            Set<String> a = new LinkedHashSet<>();
            if (!c.artist().isEmpty()) {
                a.add(c.artist());
                a.addAll(artistVariants(c.artistFull()));
            }

            this.artists = new ArrayList<>(a);
            this.durationSec = browser && durationSec < BROWSER_MIN_DURATION_SEC ? 0L : Math.max(0L, durationSec);
            this.toleranceSec = browser ? BROWSER_TOLERANCE_SEC : TOLERANCE_SEC;
            this.artistUncertain = browser || c.artist().isEmpty();
            this.wanted = versionWords(String.join(" ", c.hints()));
        }

        boolean durationKnown() {
            return this.durationSec > 0L;
        }

        /** Score of a record, or {@code Double.NEGATIVE_INFINITY} when it must not be used. */
        double judge(String theirTitle, String theirArtist, double theirDurationSec, boolean titleOnly) {
            double t = bestTitle(this.titles, theirTitle);
            if (t < (titleOnly ? 0.9 : 0.8)) {
                return Double.NEGATIVE_INFINITY;
            }

            boolean durationKnown = this.durationKnown() && theirDurationSec > 0.0;
            double diff = durationKnown ? Math.abs(theirDurationSec - this.durationSec) : 0.0;
            if (durationKnown && diff > this.toleranceSec) {
                return Double.NEGATIVE_INFINITY;
            }

            double a = bestArtist(this.artists, theirArtist);
            if (a < 0.5 && !(titleOnly && this.artistUncertain && durationKnown)) {
                return Double.NEGATIVE_INFINITY;
            }

            double s = score(t, Math.max(a, 0.5), diff, durationKnown);
            for (String v : versionWords(theirTitle)) {
                s += this.wanted.contains(v) ? 0.2 : -0.6;
            }

            return s;
        }
    }
}
