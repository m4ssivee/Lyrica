package io.github.m4ssivee.lyrica.core;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Optional;

public final class LrcFiles {
    private static final Charset[] STRICT = Charset.isSupported("windows-1254")
        ? new Charset[]{StandardCharsets.UTF_8, Charset.forName("windows-1254")}
        : new Charset[]{StandardCharsets.UTF_8};

    private LrcFiles() {
    }

    public static String nameFor(String artist, String title) {
        return clean(artist) + " - " + clean(title) + ".lrc";
    }

    public static Optional<String> find(Collection<String> names, String artist, String title) {
        if (title != null && !title.isBlank()) {
            String wanted = nameFor(artist, title);
            return names.stream().filter(wanted::equalsIgnoreCase).findFirst();
        } else {
            return Optional.empty();
        }
    }

    public static String decode(byte[] bytes) {
        int start = bytes.length >= 3 && (bytes[0] & 255) == 239 && (bytes[1] & 255) == 187 && (bytes[2] & 255) == 191 ? 3 : 0;
        ByteBuffer in = ByteBuffer.wrap(bytes, start, bytes.length - start);

        for (Charset cs : STRICT) {
            try {
                return cs.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(in.duplicate())
                    .toString();
            } catch (CharacterCodingException ignored) {
            }
        }

        return new String(bytes, start, bytes.length - start, StandardCharsets.ISO_8859_1);
    }

    private static String clean(String s) {
        StringBuilder b = new StringBuilder();
        String in = s == null ? "" : s.strip();

        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            b.append(c >= ' ' && "\\/:*?\"<>|".indexOf(c) < 0 ? c : '_');
        }

        int end = b.length();

        while (end > 0 && (b.charAt(end - 1) == '.' || b.charAt(end - 1) == ' ')) {
            end--;
        }

        return b.substring(0, end);
    }
}
