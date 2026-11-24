package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.core.WordEmphasis;
import io.github.m4ssivee.lyrica.core.WordFx;
import io.github.m4ssivee.lyrica.core.fx.Burst;
import io.github.m4ssivee.lyrica.core.fx.FxTheme;
import io.github.m4ssivee.lyrica.core.fx.IconSpot;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class LineFx {
    static final int SPARKS = 14;
    long startMs;
    String text;
    long seenFrame;
    int word = -1;
    FxTheme theme;
    long wordStartMs;
    long wordMs;
    int key = -1;
    long keyStartMs;
    boolean keyWord;
    boolean chorus;
    int seed;
    Burst.Spark[] sparks;
    IconSpot.Spot spot;
    boolean spotDone;
    boolean particlesSent;
    Object stack;

    boolean is(LineBox b) {
        return this.text != null && this.startMs == b.startMs && this.stack == b.stack && this.text.equals(b.text);
    }

    void start(LineBox b, PlaybackView v, Look look, Set<String> hooks) {
        this.startMs = b.startMs;
        this.text = b.text;
        this.stack = b.stack;
        this.seed = (int)(b.startMs * 2654435761L >>> 16) ^ b.text.hashCode();
        this.spot = null;
        this.spotDone = false;
        this.particlesSent = false;
        String[] words = v.words();
        this.word = FxTheme.firstThemed(words, look.themeMask);
        boolean turkish = FxTheme.turkishLine(words);
        this.theme = this.word < 0 ? null : FxTheme.of(words[this.word], turkish);
        if (this.theme == null) {
            this.word = -1;
        }

        if (this.word >= 0) {
            this.wordStartMs = startOf(v, this.word);
            long[] starts = v.wordStartMs();
            long[] ends = v.wordEndMs();
            this.wordMs = v.wordTimed() && starts != null && ends != null && this.word < starts.length
                ? Math.max(0L, ends[this.word] - starts[this.word])
                : Math.max(1L, v.lineEndMs() - v.lineStartMs()) / words.length;
        }

        this.key = words.length == 0 ? -1 : WordEmphasis.pick(words, hooks);
        this.keyStartMs = this.key >= 0 ? startOf(v, this.key) : 0L;
        this.keyWord = this.word >= 0 && this.key == this.word;
        this.chorus = WordFx.isChorus(v.lyrics(), b.text);
        this.sparks = this.chorus ? Burst.sparks(this.seed, 14) : null;
    }

    private static long startOf(PlaybackView v, int i) {
        long[] starts = v.wordStartMs();
        if (v.wordTimed() && starts != null && i < starts.length) {
            return starts[i];
        }

        long len = Math.max(1L, v.lineEndMs() - v.lineStartMs());
        return v.lineStartMs() + len * i / Math.max(1, v.words().length);
    }
}
