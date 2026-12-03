package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
final class NowPlayingCard extends Panel {
    private static final float PAD = 17.0F;
    private static final float COVER = 104.0F;
    private static final float RIGHT_W = 178.0F;
    private static final float GAP = 18.0F;
    private static final int SOFT = -2762526;
    private static final int DIM = Theme.white(0.62F);
    private static final int PILL_TEXT = -12104;
    private static final float[] BARS = new float[]{0.3F, 0.62F, 1.0F, 0.48F, 0.76F, 0.36F, 0.88F, 0.54F, 0.24F, 0.7F, 0.42F, 0.58F};
    private static final boolean[] STRONG = new boolean[]{false, false, true, false, true, false, true, false, false, true, false, false};
    private static final int OFFSET_STEP_MS = 100;
    private final Rect cover;
    private final Rect middle;
    private final Rect right;

    NowPlayingCard(Rect bounds) {
        super(bounds, 0.0F, 0, 0);
        float x = bounds.x() + 17.0F;
        float y = bounds.y() + 17.0F;
        this.cover = new Rect(x, y, 104.0F, 104.0F);
        this.right = new Rect(bounds.right() - 17.0F - 178.0F, y, 178.0F, 104.0F);
        float mx = x + 104.0F + 18.0F;
        this.middle = new Rect(mx, y, this.right.x() - 18.0F - mx, 104.0F);
        this.add(new NowPlayingCard.Step(new Rect(this.right.x(), this.right.bottom() - 44.0F, 44.0F, 44.0F), false, 100))
            .tooltip(I18n.get("lyrica.studio.earlier"))
            .disabledWhen(DisabledReasons.NO_TRACK);
        this.add(new NowPlayingCard.Step(new Rect(this.right.right() - 44.0F, this.right.bottom() - 44.0F, 44.0F, 44.0F), true, -100))
            .tooltip(I18n.get("lyrica.studio.later"))
            .disabledWhen(DisabledReasons.NO_TRACK);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Session session = Session.get();
        PlaybackView v = session.view();
        Palette p = v.palette();
        Draw.gradient(g, this.bounds, 18.0F, Theme.alpha(p.primary(), 0.24F), Theme.alpha(p.secondary(), 0.16F), true);
        Draw.ring(g, this.bounds, 18.0F, 1.0F, Theme.white(0.09F));
        this.drawCover(g, v.demo() ? null : session.coverTexture(), p);
        this.drawTitleRow(g, v);
        this.drawLines(g, v, session.look());
        this.drawProgress(g, v);
        this.drawMeter(g, v, p, nowMs);
        this.drawOffset(g, session);
        super.render(g, mx, my, nowMs);
    }

    private void drawCover(GuiGraphics g, Identifier texture, Palette p) {
        if (texture == null) {
            Draw.gradient(g, this.cover, 14.0F, 0xFF000000 | p.primary(), 0xFF000000 | p.secondary(), false);
            Draw.gradient(g, this.cover, 14.0F, 0, 1713578058, true);
        } else {
            Gui2D.push(g);
            Gui2D.translate(g, this.cover.x(), this.cover.y());
            Gui2D.scale(g, 0.8125F, 0.8125F);
            g.blit(Gui2D.TEXTURED, texture, 0, 0, 0.0F, 0.0F, 128, 128, 128, 128, -1);
            Gui2D.pop(g);
        }
    }

    private void drawTitleRow(GuiGraphics g, PlaybackView v) {
        float x = this.middle.x();
        float baseline = this.middle.y() + 24.0F;
        float pillW = v.demo() ? Draw.width(Fonts.Face.UI_BOLD, I18n.get("lyrica.studio.demo"), 11.0F) + 16.0F + 16.0F : 0.0F;
        Fonts.Face tf = StudioDraw.faceFor(Fonts.Face.BOLD, v.title());
        String title = StudioDraw.ellipsize(tf, v.title(), 24.0F, this.middle.w() * 0.62F);
        Draw.text(g, tf, title, x, baseline - 20.76F, 24.0F, -789256);
        x += Draw.width(tf, title, 24.0F) + 10.0F;
        Fonts.Face af = StudioDraw.faceFor(Fonts.Face.UI, v.artist());
        String artist = StudioDraw.ellipsize(af, v.artist(), 14.0F, Math.max(0.0F, this.middle.right() - x - pillW));
        Draw.text(g, af, artist, x, baseline - 12.0925F, 14.0F, -2762526);
        x += Draw.width(af, artist, 14.0F);
        if (v.demo()) {
            String demo = I18n.get("lyrica.studio.demo");
            Rect pill = new Rect(x + 16.0F, baseline - 15.0F, pillW - 16.0F, 21.0F);
            Draw.rounded(g, pill, 10.5F, 1375731712);
            Draw.text(g, Fonts.Face.UI_BOLD, demo, pill.x() + 8.0F, pill.centerY() - 5.5F, 11.0F, -12104);
        }
    }

    private void drawLines(GuiGraphics g, PlaybackView v, Look look) {
        float x = this.middle.x();
        float w = this.middle.w();
        line(g, v.previous(), x, this.middle.y() + 38.5F, w);
        line(g, v.next(), x, this.middle.y() + 81.0F, w);
        if (v.lineIndex() < 0 && v.lyricsState() != PlaybackView.LyricsState.WORD_TIMED && v.lyricsState() != PlaybackView.LyricsState.LINE_TIMED) {
            String key = ViewText.status(v).name().toLowerCase(Locale.ROOT);
            line(g, I18n.get("lyrica.studio.status." + key), x, this.middle.y() + 59.75F, w);
        } else {
            String[] words = v.words();
            if (words.length != 0) {
                int highlight = 0xFF000000 | (look.colorsFromCover ? v.palette().highlight() : look.highlightColor);
                Fonts.Face face = StudioDraw.faceFor(Fonts.Face.BOLD, v.current());
                float full = Draw.width(face, String.join(" ", words), 19.0F);
                float size = full > w ? Math.max(12.0F, 19.0F * w / full) : 19.0F;
                float space = Math.max(Draw.width(face, " ", size), size * 0.3F);
                float y = this.middle.y() + 59.75F - size / 2.0F;
                g.enableScissor((int)x, (int)this.middle.y(), (int)Math.ceil(this.middle.right()), (int)Math.ceil(this.middle.bottom()));

                for (int i = 0; i < words.length; i++) {
                    double fill = i < v.fills().length ? v.fills()[i] : 0.0;
                    int color = fill >= 1.0 ? -1 : (fill > 0.0 ? highlight : DIM);
                    Draw.text(g, face, words[i], x, y, size, color);
                    x += Draw.width(face, words[i], size) + space;
                }

                g.disableScissor();
            }
        }
    }

    private static void line(GuiGraphics g, String s, float x, float centerY, float w) {
        if (s != null && !s.isBlank()) {
            Fonts.Face face = StudioDraw.faceFor(Fonts.Face.UI, s);
            Draw.text(g, face, StudioDraw.ellipsize(face, s.strip(), 12.0F, w), x, centerY - 6.0F, 12.0F, DIM);
        }
    }

    private void drawProgress(GuiGraphics g, PlaybackView v) {
        float cy = this.middle.bottom() - 7.25F;
        long position = Math.max(0L, Math.min(v.positionMs(), v.durationMs() > 0L ? v.durationMs() : v.positionMs()));
        String left = ViewText.clock(position);
        String right = ViewText.clock(v.durationMs());
        Draw.text(g, Fonts.Face.UI, left, this.middle.x(), cy - 6.0F, 12.0F, -2762526);
        float rw = Draw.width(Fonts.Face.UI, right, 12.0F);
        Draw.text(g, Fonts.Face.UI, right, this.middle.right() - rw, cy - 6.0F, 12.0F, -2762526);
        float bx = this.middle.x() + Draw.width(Fonts.Face.UI, left, 12.0F) + 10.0F;
        float bw = this.middle.right() - rw - 10.0F - bx;
        Draw.rounded(g, new Rect(bx, cy - 2.0F, bw, 4.0F), 2.0F, Theme.white(0.16F));
        float f = ViewText.progress(v.positionMs(), v.durationMs());
        Draw.rounded(g, new Rect(bx, cy - 2.0F, Math.max(4.0F, bw * f), 4.0F), 2.0F, 0xFF000000 | v.palette().primary());
    }

    private void drawMeter(GuiGraphics g, PlaybackView v, Palette p, long nowMs) {
        boolean moving = v.demo() || v.player() == PlaybackView.PlayerState.PLAYING;
        float bw = (this.right.w() - 4 * (BARS.length - 1)) / BARS.length;

        for (int i = 0; i < BARS.length; i++) {
            float k = moving ? 0.7F + 0.3F * (float)Math.sin(nowMs * 0.006 + i * 1.3) : 1.0F;
            float h = Math.max(4.0F, 40.0F * BARS[i] * k);
            int color = 0xFF000000 | (STRONG[i] ? p.primary() : p.highlight());
            Draw.rounded(g, new Rect(this.right.x() + i * (bw + 4.0F), this.right.y() + 40.0F - h, bw, h), 2.0F, color);
        }
    }

    private void drawOffset(GuiGraphics g, Session session) {
        Rect box = new Rect(this.right.x() + 50.0F, this.right.bottom() - 44.0F, this.right.w() - 100.0F, 44.0F);
        Draw.rounded(g, box, 12.0F, 1073741824);
        String value = ViewText.offset(session.offsetMs());
        Draw.text(g, Fonts.Face.UI_BOLD, value, box.centerX() - Draw.width(Fonts.Face.UI_BOLD, value, 13.0F) / 2.0F, box.y() + 9.5F, 13.0F, -789256);
        String label = I18n.get("lyrica.studio.offset");
        Draw.text(g, Fonts.Face.UI, label, box.centerX() - Draw.width(Fonts.Face.UI, label, 10.5F) / 2.0F, box.y() + 24.75F, 10.5F, -2762526);
    }

    @Environment(EnvType.CLIENT)
    private static final class Step extends Widget {
        private final boolean plus;
        private final int deltaMs;

        Step(Rect bounds, boolean plus, int deltaMs) {
            super(bounds);
            this.plus = plus;
            this.deltaMs = deltaMs;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            boolean on = !Session.get().view().demo();
            Draw.rounded(g, this.bounds, 12.0F, Theme.mix(1073741824, 1090519039, on ? 0.25F * h : 0.0F));
            Draw.ring(g, this.bounds, 12.0F, 1.0F, Theme.white(0.16F + (on ? 0.12F * h : 0.0F)));
            int color = on ? -789256 : Theme.fade(-789256, 0.4F);
            float cx = this.bounds.centerX();
            float cy = this.bounds.centerY();
            Draw.rounded(g, new Rect(cx - 5.5F, cy - 0.9F, 11.0F, 1.8F), 0.9F, color);
            if (this.plus) {
                Draw.rounded(g, new Rect(cx - 0.9F, cy - 5.5F, 1.8F, 11.0F), 0.9F, color);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                Session.get().nudgeOffset(this.deltaMs);
                return true;
            } else {
                return false;
            }
        }
    }
}
