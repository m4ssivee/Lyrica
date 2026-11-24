package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.WordEmphasis;
import io.github.m4ssivee.lyrica.core.WordFx;
import io.github.m4ssivee.lyrica.core.motion.Durations;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.motion.Sway;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.StageLines;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class Shown {
    LyricText.Layout layout;
    final TextLayouts.Extras extras = new TextLayouts.Extras();
    final MotionDraw.Motion motion = new MotionDraw.Motion();
    boolean chorus;
    int key = -1;
    int seed;
    long startMs;
    long endMs;
    long[] revealMs;
    long leftAtMs = -1L;

    void prepare(Look look) {
        this.extras.stretch = look.stretch;
        this.extras.keyWord = look.keyWordsBig ? this.key : -1;
        this.extras.keyScale = 1.18F;
    }

    void pose(StageLines.Line line, Look look, long pos, long eventMs, LyricText.Layout l) {
        long dur = this.endMs - this.startMs;
        boolean big = this.chorus && look.chorusBig;
        MotionDraw.Motion m = this.motion;
        m.entrance = look.entrance;
        m.entranceT = LinePhase.entranceT(pos, this.startMs, LinePhase.entranceMs(look.speed, dur, big));
        if (line.dying()) {
            if (this.leftAtMs < 0L) {
                this.leftAtMs = LinePhase.leftAt(pos, this.startMs, eventMs);
            }
        } else {
            this.leftAtMs = -1L;
        }

        m.exit = LineMotion.pick(look.exit, this.seed);
        m.exitT = LinePhase.exitT(pos, this.leftAtMs, Durations.exitMs(look.speed, dur));
        m.fill = LineMotion.pick(look.fill, this.seed);
        m.seed = this.seed;
        m.lineScale = LinePhase.chorusScale(m.entranceT, big);
        m.swayDx = Sway.dx(look.sway, pos, this.seed);
        m.swayDy = Sway.dy(look.sway, pos, this.seed);
        m.posMs = pos;
        m.lineStartMs = this.startMs;
        m.lineEndMs = this.endMs;
        m.wordStartMs = this.extras.startMs;
    }

    @Environment(EnvType.CLIENT)
    static final class Maker {
        private Lyrics hooksOf;
        private Set<String> hooks = Set.of();

        Shown of(StageLines.Line line, PlaybackView v, Look look) {
            if (line.cache instanceof Shown st) {
                return st;
            } else {
                Shown st = new Shown();
                Lyrics lyrics = v.lyrics();
                if (lyrics != this.hooksOf) {
                    this.hooksOf = lyrics;
                    this.hooks = lyrics == null ? Set.of() : WordEmphasis.hookWords(lyrics);
                }

                String text = line.text();
                String trimmed = text.trim();
                st.chorus = WordFx.isChorus(lyrics, text);
                st.key = trimmed.isEmpty() ? -1 : WordEmphasis.pick(trimmed.split("\\s+"), this.hooks);
                st.startMs = line.startMs();
                st.seed = LinePhase.seed(text.hashCode(), st.startMs);
                boolean live = text.equals(v.current()) && line.startMs() == v.lineStartMs();
                st.endMs = live ? v.lineEndMs() : st.startMs + 3000L;
                st.extras.wordTimed = live && v.wordTimed();
                st.extras.startMs = st.extras.wordTimed ? v.wordStartMs() : null;
                st.extras.endMs = st.extras.wordTimed ? v.wordEndMs() : null;
                st.extras.endReal = st.extras.wordTimed ? v.wordEndReal() : null;
                line.cache = st;
                return st;
            }
        }
    }
}
