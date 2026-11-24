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
}
