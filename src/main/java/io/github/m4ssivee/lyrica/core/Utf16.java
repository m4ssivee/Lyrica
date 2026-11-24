package io.github.m4ssivee.lyrica.core;

public final class Utf16 {
    private Utf16() {
    }

    public static String stripLoneSurrogates(String s) {
        if (s != null && hasLone(s)) {
            StringBuilder b = new StringBuilder(s.length());

            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
                    b.append(c).append(s.charAt(++i));
                } else if (!Character.isSurrogate(c)) {
                    b.append(c);
                }
            }

            return b.toString();
        } else {
            return s;
        }
    }

    private static boolean hasLone(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
                i++;
            } else if (Character.isSurrogate(c)) {
                return true;
            }
        }

        return false;
    }

    public static String clip(String s, int max) {
        if (s.length() <= max) {
            return s;
        }

        int end = max;
        if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1)) && Character.isLowSurrogate(s.charAt(end))) {
            end--;
        }

        return s.substring(0, end);
    }
}
