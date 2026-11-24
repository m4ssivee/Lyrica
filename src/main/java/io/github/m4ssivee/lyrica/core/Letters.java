package io.github.m4ssivee.lyrica.core;

import java.util.Arrays;

public final class Letters {
    private Letters() {
    }

    public static int[] bounds(String s) {
        if (s != null && !s.isEmpty()) {
            int[] tmp = new int[s.length() + 1];
            int n = 0;
            int i = 0;

            while (i < s.length()) {
                int cp = s.codePointAt(i);
                if (n == 0 || !isMark(cp)) {
                    tmp[n++] = i;
                }

                i += Character.charCount(cp);
            }

            tmp[n++] = s.length();
            return Arrays.copyOf(tmp, n);
        } else {
            return new int[]{0};
        }
    }

    public static String[] split(String s) {
        int[] b = bounds(s);
        String[] out = new String[b.length - 1];

        for (int k = 0; k < out.length; k++) {
            out[k] = s.substring(b[k], b[k + 1]);
        }

        return out;
    }

    public static boolean isMark(int cp) {
        int t = Character.getType(cp);
        return t == 6 || t == 7 || t == 8;
    }
}
