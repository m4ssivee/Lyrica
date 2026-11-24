package io.github.m4ssivee.lyrica.core.motion;

import java.util.Arrays;
import java.util.Set;

public final class Stretch {
    private static final String VOWELS = "aeiouıöüAEIOUİÖÜIáàâäãåéèêëíìîïóòôõúùûÁÀÂÄÃÅÉÈÊËÍÌÎÏÓÒÔÕÚÙÛ";
    private static final Set<String> SOUNDED_E = Set.of(
        "maybe", "be", "me", "he", "she", "we", "the", "ye", "bye", "dye", "recipe", "cafe", "karaoke", "adobe", "anime"
    );
    private static final Set<String> NEVER = Set.of("eye", "queue");

    private Stretch() {
    }

    public static int[] plan(String[] words, long[] startMs, long[] endMs, boolean wordTimed) {
        return plan(words, startMs, endMs, wordTimed, null);
    }

    public static int[] plan(String[] words, long[] startMs, long[] endMs, boolean wordTimed, boolean[] real) {
        int n = words == null ? 0 : words.length;
        int[] out = new int[n];
        if (wordTimed && n >= 3 && startMs != null && endMs != null && startMs.length == n && endMs.length == n) {
            long[] dur = new long[n];

            for (int i = 0; i < n; i++) {
                dur[i] = endMs[i] - startMs[i];
            }

            int best = -1;
            long bestMedian = 0L;

            for (int i = 0; i < n; i++) {
                if ((real == null || i >= real.length || real[i]) && realOthers(n, i, real) >= 2) {
                    long median = medianOfOthers(dur, i, real);
                    if (dur[i] >= 900L && dur[i] >= 2.2 * median && hasVowel(words[i]) && (best < 0 || dur[i] > dur[best])) {
                        best = i;
                        bestMedian = median;
                    }
                }
            }

            if (best >= 0) {
                out[best] = Math.clamp(Math.round((dur[best] - bestMedian) / 180.0), 2, 8);
            }

            return out;
        } else {
            return out;
        }
    }

    static int realOthers(int n, int skip, boolean[] real) {
        int k = 0;

        for (int i = 0; i < n; i++) {
            if (i != skip && (real == null || i >= real.length || real[i])) {
                k++;
            }
        }

        return k;
    }

    public static long medianOfOthers(long[] dur, int skip) {
        return medianOfOthers(dur, skip, null);
    }

    public static long medianOfOthers(long[] dur, int skip, boolean[] real) {
        if (real == null) {
            long[] o = new long[Math.max(dur.length - 1, 0)];
            int i = 0;
            int k = 0;

            while (i < dur.length) {
                if (i != skip) {
                    o[k++] = dur[i];
                }

                i++;
            }

            return median(o);
        } else {
            long[] o = new long[dur.length];
            int k = 0;

            for (int i = 0; i < dur.length; i++) {
                if (i != skip && (i >= real.length || real[i])) {
                    o[k++] = dur[i];
                }
            }

            return median(Arrays.copyOf(o, k));
        }
    }

    static long median(long[] v) {
        if (v.length == 0) {
            return 0L;
        }

        long[] s = (long[])v.clone();
        Arrays.sort(s);
        int m = s.length / 2;
        return s.length % 2 == 1 ? s[m] : Math.round((s[m - 1] + s[m]) / 2.0);
    }

    public static int shown(int maxExtra, long startMs, long endMs, long medianMs, long nowMs) {
        if (maxExtra <= 0) {
            return 0;
        } else if (nowMs >= endMs) {
            return maxExtra;
        } else {
            long from = startMs + Math.max(medianMs, 0L);
            if (nowMs > from && endMs > from) {
                double f = (double)(nowMs - from) / (endMs - from);
                return Math.min(maxExtra, (int)Math.floor(f * maxExtra));
            } else {
                return 0;
            }
        }
    }

    public static String text(String word, int extra) {
        return text(word, extra, false);
    }

    public static String text(String word, int extra, boolean turkishLine) {
        if (word == null) {
            return "";
        }

        int at = target(word, turkishLine);
        if (extra > 0 && at >= 0) {
            char c = word.charAt(at);
            char rep = allUpper(word) ? c : Character.toLowerCase(c);
            StringBuilder sb = new StringBuilder(word.length() + extra);
            sb.append(word, 0, at + 1);

            for (int i = 0; i < extra; i++) {
                sb.append(rep);
            }

            sb.append(word, at + 1, word.length());
            return sb.toString();
        } else {
            return word;
        }
    }

    public static int at(String word, boolean turkishLine) {
        return word == null ? -1 : target(word, turkishLine);
    }

    public static String widest(String word, int maxExtra) {
        return text(word, maxExtra);
    }

    private static boolean isVowel(char c) {
        return "aeiouıöüAEIOUİÖÜIáàâäãåéèêëíìîïóòôõúùûÁÀÂÄÃÅÉÈÊËÍÌÎÏÓÒÔÕÚÙÛ".indexOf(c) >= 0;
    }

    private static boolean vowelAt(String w, int i, int last) {
        char c = w.charAt(i);
        return isVowel(c) ? true : i == last && i >= 1 && (c == 'y' || c == 'Y') && Character.isLetter(w.charAt(i - 1)) && !isVowel(w.charAt(i - 1));
    }

    private static boolean hasVowel(String w) {
        return target(w, false) >= 0;
    }

    private static int target(String w, boolean turkish) {
        if (w != null && !NEVER.contains(letters(w))) {
            int last = w.length() - 1;

            while (last >= 0 && !Character.isLetter(w.charAt(last))) {
                last--;
            }

            if (last < 0) {
                return -1;
            }

            char lc = Character.toLowerCase(w.charAt(last));
            if (turkish) {
                for (int i = last; i >= 0; i--) {
                    if (vowelAt(w, i, last)) {
                        return i;
                    }
                }

                return -1;
            } else {
                if (last >= 1 && lc == 'y' && Character.toLowerCase(w.charAt(last - 1)) == 'e') {
                    return last;
                }

                if (last >= 2
                    && lc == 'e'
                    && Character.toLowerCase(w.charAt(last - 1)) == 'u'
                    && Character.isLetter(w.charAt(last - 2))
                    && !isVowel(w.charAt(last - 2))) {
                    return last - 1;
                }

                if (last >= 1
                    && lc == 'e'
                    && Character.isLetter(w.charAt(last - 1))
                    && !isVowel(w.charAt(last - 1))
                    && letters(w).length() > 2
                    && !SOUNDED_E.contains(letters(w))) {
                    for (int i = last - 2; i >= 0; i--) {
                        if (vowelAt(w, i, last)) {
                            return i;
                        }
                    }
                }

                for (int i = last; i >= 0; i--) {
                    if (vowelAt(w, i, last)) {
                        return i;
                    }
                }

                return -1;
            }
        } else {
            return -1;
        }
    }

    private static String letters(String w) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < w.length(); i++) {
            if (Character.isLetter(w.charAt(i))) {
                sb.append(Character.toLowerCase(w.charAt(i)));
            }
        }

        return sb.toString();
    }

    private static boolean allUpper(String w) {
        boolean any = false;

        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isLetter(c)) {
                if (!Character.isUpperCase(c)) {
                    return false;
                }

                any = true;
            }
        }

        return any;
    }
}
