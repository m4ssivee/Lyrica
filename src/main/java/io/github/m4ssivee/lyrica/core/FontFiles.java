package io.github.m4ssivee.lyrica.core;

import java.nio.charset.StandardCharsets;

public final class FontFiles {
    public static final int HEADER = 4;

    private FontFiles() {
    }

    public static boolean looksLikeFont(byte[] head, long size) {
        if (head == null || size < 4L || head.length < 4) {
            return false;
        }

        if (head[0] == 0 && head[1] == 1 && head[2] == 0 && head[3] == 0) {
            return true;
        }

        String tag = new String(head, 0, 4, StandardCharsets.ISO_8859_1);
        return tag.equals("true") || tag.equals("OTTO") || tag.equals("ttcf");
    }
}
