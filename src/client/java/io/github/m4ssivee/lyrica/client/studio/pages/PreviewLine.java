package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.scene.MotionDraw;
import io.github.m4ssivee.lyrica.client.scene.TextLayouts;
import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.WordEmphasis;
import io.github.m4ssivee.lyrica.core.WordFx;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.motion.Sway;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
final class PreviewLine {
    private final TextLayouts.Extras extras = new TextLayouts.Extras();
    private final MotionDraw.Motion motion = new MotionDraw.Motion();
    private LyricText.Layout layout;
    private Lyrics hooksOf;
    private Set<String> hooks = Set.of();
    private int index = -1;
    private int key = -1;
    private long startMs = -1L;
    private boolean chorus;

    void draw(GuiGraphics g, LyricText.GuiSink sink, PlaybackView v, Look look, float centerX, float centerY, float size, float room, int envKey) {
        if (v.lineIndex() != this.index || v.lineStartMs() != this.startMs) {
            this.index = v.lineIndex();
            this.startMs = v.lineStartMs();
            if (v.lyrics() != this.hooksOf) {
                this.hooksOf = v.lyrics();
                this.hooks = this.hooksOf == null ? Set.of() : WordEmphasis.hookWords(this.hooksOf);
            }

            this.chorus = WordFx.isChorus(v.lyrics(), v.current());
            this.key = WordEmphasis.pick(v.words(), this.hooks);
        }

        sink.g = g;
        this.extras.stretch = look.stretch;
        this.extras.wordTimed = v.wordTimed();
        this.extras.startMs = v.wordStartMs();
        this.extras.endMs = v.wordEndMs();
        this.extras.endReal = v.wordEndReal();
        this.extras.keyWord = look.keyWordsBig ? this.key : -1;
        this.extras.keyScale = 1.18F;
        this.layout = LyricText.layout(this.layout, sink, v.current(), look, size, room, 1, envKey, this.extras);
        long pos = v.positionMs();
        long dur = v.lineEndMs() - v.lineStartMs();
        boolean big = this.chorus && look.chorusBig;
        int seed = LinePhase.seed(this.index, this.startMs);
        MotionDraw.Motion m = this.motion;
        m.entrance = look.entrance;
        m.entranceT = LinePhase.entranceT(pos, this.startMs, LinePhase.entranceMs(look.speed, dur, big));
        m.exitT = 0.0F;
        m.fill = look.fill;
        m.seed = seed;
        m.lineScale = LinePhase.chorusScale(m.entranceT, big);
        m.swayDx = Sway.dx(look.sway, pos, seed);
        m.swayDy = Sway.dy(look.sway, pos, seed);
        m.posMs = pos;
        m.lineStartMs = this.startMs;
        m.lineEndMs = v.lineEndMs();
        m.wordStartMs = v.wordStartMs();
        MotionDraw.line(sink, this.layout, look, v.palette(), v.fills(), 1.0F, centerX, centerY - this.layout.size / 2.0F, m);
    }
}
