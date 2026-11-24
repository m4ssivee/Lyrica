package io.github.m4ssivee.lyrica.core.play;

import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.Palette;
import java.util.ArrayList;
import java.util.List;

public final class DemoSong {
    public static final String TITLE = "Lyrica Demo";
    public static final String ARTIST = "Lyrica";
    public static final long LOOP_MS = 24000L;
    private static final long LINE_MS = 4000L;
    private static final long SUNG_MS = 3400L;
    private static final Palette PALETTE = new Palette(16742981, 8084704, 16757647);
    private static final String[] TEXT = new String[]{
        "Soft notes drift across the hills",
        "Every block hums a quiet tune",
        "Lanterns glow along the shore",
        "Rhythm walks beside the river",
        "Stars keep time above the pines",
        "Echoes carry the song home"
    };
    private static final Lyrics LYRICS = build();

    private DemoSong() {
    }

    public static Lyrics lyrics() {
        return LYRICS;
    }

    public static Palette palette() {
        return PALETTE;
    }

    private static Lyrics build() {
        List<Lyrics.Line> lines = new ArrayList<>();

        for (int i = 0; i < TEXT.length; i++) {
            long start = i * 4000L;
            String[] words = TEXT[i].split(" ");
            int total = 0;

            for (String w : words) {
                total += w.length();
            }

            long[] from = new long[words.length];
            long[] to = new long[words.length];
            int used = 0;

            for (int w = 0; w < words.length; w++) {
                from[w] = start + 3400L * used / total;
                used += words[w].length();
                to[w] = start + 3400L * used / total;
            }

            lines.add(new Lyrics.Line(start, TEXT[i], from, to));
        }

        return new Lyrics(lines, false);
    }
}
