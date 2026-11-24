package io.github.m4ssivee.lyrica.core;

import java.util.Locale;
import java.util.Set;

public final class Lang {
    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final String TURKISH_LETTERS = "çğıöşüÇĞİÖŞÜ";
    private static final Set<String> TURKISH_FUNCTION_WORDS = Set.of(
        "ve",
        "bir",
        "bu",
        "sen",
        "biz",
        "siz",
        "için",
        "gibi",
        "ama",
        "değil",
        "çok",
        "daha",
        "mi",
        "mı",
        "ki",
        "ile",
        "hiç",
        "yok",
        "benim",
        "senin",
        "beni",
        "seni",
        "bana",
        "sana"
    );

    private Lang() {
    }

    public static boolean hasTurkishLetter(String w) {
        if (w == null) {
            return false;
        }

        for (int i = 0; i < w.length(); i++) {
            if ("çğıöşüÇĞİÖŞÜ".indexOf(w.charAt(i)) >= 0) {
                return true;
            }
        }

        return false;
    }

    public static boolean turkishLine(String[] words) {
        if (words == null) {
            return false;
        }

        for (String word : words) {
            String w = trim(word);
            if (!w.isEmpty()) {
                if (hasTurkishLetter(w)) {
                    return true;
                }

                if (TURKISH_FUNCTION_WORDS.contains(w.toLowerCase(Locale.ROOT)) || TURKISH_FUNCTION_WORDS.contains(w.toLowerCase(TR))) {
                    return true;
                }
            }
        }

        return false;
    }

    private static String trim(String word) {
        if (word == null) {
            return "";
        }

        int s = 0;
        int e = word.length();

        while (s < e && !Character.isLetter(word.charAt(s))) {
            s++;
        }

        while (e > s && !Character.isLetter(word.charAt(e - 1))) {
            e--;
        }

        return word.substring(s, e);
    }
}
