package io.github.m4ssivee.lyrica.core.play;

import java.util.Locale;

public final class Caps {
    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final String TURKISH_LETTERS = "ğĞşŞıİ";

    private Caps() {
    }

    public static String upper(String line) {
        return upper(line, line);
    }

    public static String upper(String text, String line) {
        return text.toUpperCase(hasTurkishLetter(line) ? TURKISH : Locale.ROOT);
    }

    private static boolean hasTurkishLetter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if ("ğĞşŞıİ".indexOf(text.charAt(i)) >= 0) {
                return true;
            }
        }

        return false;
    }
}
