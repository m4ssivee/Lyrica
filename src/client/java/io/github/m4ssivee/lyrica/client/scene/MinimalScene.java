package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.Easing;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.settings.FontChoice;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Fit;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
final class MinimalScene implements SceneRenderer {
    private static final float MARGIN = 12.0F;
    private static final float W = 300.0F;
    private static final float H = 72.0F;
    private static final float PAD = 12.0F;
    private static final float COVER = 48.0F;
    private static final float RADIUS = 16.0F;
    private static final float TITLE = 14.0F;
    private static final float ARTIST = 11.5F;
    private static final float LINE = 13.0F;
    private static final long LINE_IN_MS = 250L;
    private static final int PANEL = -535488217;
    private static final int EDGE = 402653183;
    private static final int ARTIST_RGB = -5656899;
    private static final int MUTED = -7235672;
    private int lineIndex = -1;
    private long lineStartMs = -1L;
    private long lineShownMs;
    private String source = "";
    private String shown = "";
    private boolean caps;
    private FontChoice font;
    private Fonts.Face face = Fonts.Face.UI;

    @Override
    public void clearCaches() {
        this.source = "";
        this.shown = "";
        this.font = null;
    }

    @Override
    public void hud(GuiGraphics g, PlaybackView v, Look look, long nowMs) {
        float s = Fit.of(g.guiWidth(), g.guiHeight()).scale();
        float ox = 0.0F;
        float oy = 0.0F;
        FrameGuide guide = ClipMode.guide();
        if (guide != null) {
            Rect safe = guide.safe(g.guiWidth(), g.guiHeight());
            s = Math.min(s, safe.w() / 324.0F);
            ox = safe.x() / s;
            oy = safe.y() / s;
        }

        g.pose().pushMatrix();
        g.pose().scale(s, s);
        Rect card = new Rect(ox + 12.0F, oy + 12.0F, 300.0F, 72.0F);
        Draw.rounded(g, card, 16.0F, -535488217);
        Draw.ring(g, card, 16.0F, 1.0F, 402653183);
        Rect cover = new Rect(card.x() + 12.0F, card.y() + 12.0F, 48.0F, 48.0F);
        drawCover(g, cover, v.demo() ? null : Session.get().coverTexture(), v.palette());
        float x = cover.right() + 12.0F;
        float room = card.right() - 12.0F - x;
        Fonts.Face tf = StudioDraw.faceFor(Fonts.Face.UI_BOLD, v.title());
        Draw.text(g, tf, StudioDraw.ellipsize(tf, v.title(), 14.0F, room), x, card.y() + 11.0F, 14.0F, -789256);
        Fonts.Face af = StudioDraw.faceFor(Fonts.Face.UI, v.artist());
        Draw.text(g, af, StudioDraw.ellipsize(af, v.artist(), 11.5F, room), x, card.y() + 29.0F, 11.5F, -5656899);
        this.drawLine(g, v, look, x, card.y() + 47.0F, room, nowMs);
        g.pose().popMatrix();
    }

    private void drawLine(GuiGraphics g, PlaybackView v, Look look, float x, float y, float room, long nowMs) {
        boolean lyrics = v.lyricsState() == PlaybackView.LyricsState.WORD_TIMED || v.lyricsState() == PlaybackView.LyricsState.LINE_TIMED;
        if (!lyrics) {
            String status = I18n.get("lyrica.studio.status." + ViewText.status(v).name().toLowerCase(Locale.ROOT));
            Fonts.Face f = Fonts.Face.UI;
            Draw.text(g, f, StudioDraw.ellipsize(f, status, 12.0F, room), x, y + 0.5F, 12.0F, -7235672);
        } else if (v.words().length != 0) {
            if (v.lineIndex() != this.lineIndex || v.lineStartMs() != this.lineStartMs) {
                this.lineIndex = v.lineIndex();
                this.lineStartMs = v.lineStartMs();
                this.lineShownMs = nowMs;
            }

            float alpha = (float)Easing.easeOutCubic(Easing.clamp01((nowMs - this.lineShownMs) / 250.0));
            if (!v.current().equals(this.source) || look.allCaps != this.caps || look.font != this.font) {
                this.source = v.current();
                this.caps = look.allCaps;
                this.font = look.font;
                this.shown = this.caps ? LyricText.upper(this.source) : this.source;
                this.face = StudioDraw.faceFor(Fonts.of(this.font), this.shown);
            }

            int argb = Theme.alpha(LyricText.highlight(look, v.palette()), alpha);
            if (argb >>> 24 >= 4) {
                Draw.text(g, this.face, StudioDraw.ellipsize(this.face, this.shown, 13.0F, room), x, y, 13.0F, argb);
            }
        }
    }

    private static void drawCover(GuiGraphics g, Rect cover, Identifier texture, Palette p) {
        if (texture == null) {
            Draw.gradient(g, cover, 8.0F, 0xFF000000 | p.primary(), 0xFF000000 | p.secondary(), false);
        } else {
            g.pose().pushMatrix();
            g.pose().translate(cover.x(), cover.y());
            g.pose().scale(cover.w() / 128.0F, cover.h() / 128.0F);
            g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0F, 0.0F, 128, 128, 128, 128, -1);
            g.pose().popMatrix();
        }
    }
}
