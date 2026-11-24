package io.github.m4ssivee.lyrica.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class WordEmphasis {
    private static final Set<String> STOP_WORDS = Set.of(
        "the",
        "and",
        "you",
        "your",
        "that",
        "with",
        "this",
        "have",
        "for",
        "are",
        "was",
        "but",
        "not",
        "all",
        "can",
        "will",
        "just",
        "like",
        "from",
        "they",
        "them",
        "what",
        "when",
        "were",
        "been",
        "into",
        "than",
        "then",
        "there",
        "here",
        "about",
        "would",
        "could",
        "should",
        "dont",
        "cant",
        "wont",
        "its",
        "ive",
        "youre",
        "thats",
        "gonna",
        "wanna",
        "cause",
        "yeah",
        "oh",
        "got",
        "get",
        "let",
        "say",
        "said",
        "bir",
        "bu",
        "şu",
        "ve",
        "ile",
        "için",
        "gibi",
        "daha",
        "çok",
        "ama",
        "ben",
        "sen",
        "biz",
        "siz",
        "onlar",
        "neden",
        "her",
        "hiç",
        "beni",
        "seni",
        "onu",
        "bana",
        "sana",
        "ona",
        "benim",
        "senin",
        "olan",
        "var",
        "yok",
        "kadar",
        "sonra",
        "önce",
        "bile",
        "ise",
        "yine",
        "artık",
        "hem"
    );
    private static final int MIN_HOOK_COUNT = 3;
    private static final int MIN_SCORE = 6;

    private WordEmphasis() {
    }

    public static Set<String> hookWords(Lyrics lyrics) {
        Map<String, Integer> counts = new HashMap<>();

        for (Lyrics.Line line : lyrics.lines()) {
            if (!line.isBlank()) {
                Set<String> seenInLine = new HashSet<>();

                for (String raw : line.text().split("\\s+")) {
                    String w = normalize(raw);
                    if (w.length() >= 4 && !STOP_WORDS.contains(w) && seenInLine.add(w)) {
                        counts.merge(w, 1, Integer::sum);
                    }
                }
            }
        }

        Set<String> hooks = new HashSet<>();
        counts.forEach((word, count) -> {
            if (count >= 3) {
                hooks.add(word);
            }
        });
        return hooks;
    }

    public static int pick(String[] words, Set<String> hooks) {
        if (words.length == 0) {
            return -1;
        }

        if (words.length == 1) {
            return letters(words[0]) >= 2 ? 0 : -1;
        }

        int best = -1;
        int bestScore = 0;

        for (int i = 0; i < words.length; i++) {
            String normalized = normalize(words[i]);
            int len = normalized.length();
            if (len >= 4 && !STOP_WORDS.contains(normalized)) {
                int score = len;
                if (hooks.contains(normalized)) {
                    score += 5;
                }

                if (isShout(words[i])) {
                    score += 6;
                }

                String w = words[i];
                if (w.endsWith("!") || w.endsWith("?")) {
                    score += 2;
                }

                if (score > bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
        }

        return bestScore >= 6 ? best : -1;
    }

    static String normalize(String word) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (Character.isLetter(c)) {
                sb.append(c);
            }
        }

        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private static int letters(String word) {
        int n = 0;

        for (int i = 0; i < word.length(); i++) {
            if (Character.isLetter(word.charAt(i))) {
                n++;
            }
        }

        return n;
    }

    private static boolean isShout(String word) {
        int letters = 0;

        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (Character.isLetter(c)) {
                if (!Character.isUpperCase(c)) {
                    return false;
                }

                letters++;
            }
        }

        return letters >= 3;
    }
}
