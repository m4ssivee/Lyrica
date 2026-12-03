package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.core.Easing;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.motion.Durations;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Fit;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
final class CinemaScene implements SceneRenderer {
    private static final float BAR = 0.11F;
    private static final long BARS_MS = 300L;
    private static final float SIZE = 30.0F;
    private static final float ROOM = 0.8F;
    private static final float ABOVE_BAR = 16.0F;
    private static final int MAX_ROWS = 2;
    private final LyricText.GuiSink sink = new LyricText.GuiSink();
    private LyricText.Layout layout;
    private float bars;
    private long lastFrameMs;
    private final TextLayouts.Extras extras = new TextLayouts.Extras();
    private final MotionDraw.Motion motion = new MotionDraw.Motion();
    private long leftAtMs = -1L;
    private Object source;
    private final LineBox.Set boxes = new LineBox.Set();

    @Override
    public void reset() {
        this.bars = 0.0F;
        this.lastFrameMs = 0L;
        this.layout = null;
        this.leftAtMs = -1L;
    }

    @Override
    public void clearCaches() {
        this.layout = null;
    }

    @Override
    public LineBox.Set lines() {
        return this.boxes;
    }

    @Override
    public void hud(GuiGraphics g, PlaybackView v, Look look, long nowMs) {
        this.boxes.clear();
        if (v.lyrics() != this.source) {
            this.source = v.lyrics();
            this.layout = null;
            this.leftAtMs = -1L;
        }

        boolean lyrics = v.lyricsState() == PlaybackView.LyricsState.WORD_TIMED || v.lyricsState() == PlaybackView.LyricsState.LINE_TIMED;
        long dt = this.lastFrameMs == 0L ? 0L : Math.min(300L, Math.max(0L, nowMs - this.lastFrameMs));
        this.lastFrameMs = nowMs;
        this.bars = Math.clamp(this.bars + (float)((lyrics ? 1 : -1) * dt) / 300.0F, 0.0F, 1.0F);
        if (!(this.bars <= 0.0F)) {
            float eased = (float)Easing.easeInOutCubic(this.bars);
            int w = g.guiWidth();
            int h = g.guiHeight();
            float barH = h * 0.11F * eased;
            int bar = Math.round(barH);
            g.fill(0, 0, w, bar, -16777216);
            g.fill(0, h - bar, w, h, -16777216);
            long pos = v.positionMs();
            MotionDraw.Motion m = this.motion;
            Fit fit = Fit.of(w, h);
            float s = fit.scale();
            FrameGuide guide = ClipMode.guide();
            Rect safe = guide == null ? null : guide.safe(w, h);
            float roomW = safe == null ? w : safe.w();
            float cx = safe == null ? w / 2.0F : safe.centerX();
            this.sink.g = g;
            double[] fills;
            if (v.words().length == 0) {
                if (this.layout == null || this.leftAtMs >= 0L && pos < this.leftAtMs) {
                    this.layout = null;
                    return;
                }

                if (this.leftAtMs < 0L) {
                    this.leftAtMs = LinePhase.leftAt(pos, m.lineStartMs, v.lineStartMs());
                }

                m.entranceT = 1.0F;
                m.exit = Exit.FADE;
                m.exitT = LinePhase.exitT(pos, this.leftAtMs, Durations.exitMs(look.speed, m.lineEndMs - m.lineStartMs));
                if (m.exitT >= 1.0F) {
                    this.layout = null;
                    return;
                }

                fills = null;
            } else {
                this.leftAtMs = -1L;
                this.extras.stretch = look.stretch;
                this.extras.wordTimed = v.wordTimed();
                this.extras.startMs = v.wordStartMs();
                this.extras.endMs = v.wordEndMs();
                this.extras.endReal = v.wordEndReal();
                this.layout = LyricText.layout(
                    this.layout, this.sink, v.current(), look, 30.0F * look.sizePercent / 100.0F, roomW / s * 0.8F, 2, Math.round(roomW) * 31 + h, this.extras
                );
                long dur = v.lineEndMs() - v.lineStartMs();
                m.entrance = LinePhase.cinemaEntrance(look.entrance);
                m.riseShare = 0.25F;
                m.entranceT = LinePhase.entranceT(pos, v.lineStartMs(), LinePhase.entranceMs(look.speed, dur, false));
                m.exitT = 0.0F;
                m.seed = LinePhase.seed(v.lineIndex(), v.lineStartMs());
                m.fill = LineMotion.pick(look.fill, m.seed);
                m.posMs = pos;
                m.lineStartMs = v.lineStartMs();
                m.lineEndMs = v.lineEndMs();
                m.wordStartMs = v.wordStartMs();
                fills = v.fills();
            }

            m.posMs = pos;
            float alpha = eased;
            float bottom = (safe == null ? h - barH : Math.min(h - barH, safe.bottom())) / s - 16.0F;
            float top = bottom - this.layout.height();
            LineBox b = this.boxes.add();
            b.hud = true;
            float left = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE;

            for (int r = 0; r < this.layout.rows.size(); r++) {
                float x0 = MotionDraw.rowStart(this.layout, r, 0.0F, pos, Float.NaN);
                left = Math.min(left, x0);
                right = Math.max(right, x0 + MotionDraw.rowWidth(this.layout, r, pos));
            }

            b.w = (right - left) * s;
            b.wideW = this.layout.widest() * s;
            b.wideX = cx - b.wideW / 2.0F;
            b.posMs = pos;
            b.h = this.layout.height() * s;
            b.x = cx + left * s;
            b.y = top * s;
            b.cap = this.layout.size * this.layout.face.capHeight() * s;
            b.pxPerUnit = 1.0F;
            b.alpha = alpha * (1.0F - m.exitT);
            b.startMs = m.lineStartMs;
            b.text = this.layout.text;
            b.current = fills != null;
            b.clipped = true;
            b.clipX0 = 0.0F;
            b.clipY0 = barH;
            b.clipX1 = w;
            b.clipY1 = h - barH;
            Gui2D.push(g);
            Gui2D.scale(g, s, s);
            MotionDraw.line(this.sink, this.layout, look, v.palette(), fills, alpha, cx / s, top, m);
            Gui2D.pop(g);
        }
    }
}
