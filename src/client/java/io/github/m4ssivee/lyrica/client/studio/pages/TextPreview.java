package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class TextPreview extends Widget {
    private static final float RADIUS = 16.0F;
    private static final float MAIN = 40.0F;
    private static final float SUB = 20.0F;
    private static final float GAP = 14.0F;
    private static final float CENTER_Y = 88.0F;
    private static final float DESIGN_PERCENT = 120.0F;
    private static final int SKY_TOP = -14930091;
    private static final int SKY_LOW = -11841654;
    private static final int GROUND_TOP = -14207444;
    private static final int GROUND_LOW = -15195621;
    private static final int PILL = -1207301102;
    private static final int PILL_TEXT = -12104;
    private final LyricText.GuiSink sink = new LyricText.GuiSink();
    private final Map<String, String> texts = new HashMap<>();
    private final TextPreview.Prepared subLine = new TextPreview.Prepared();
    private final TextPreview.Prepared firstLine = new TextPreview.Prepared();
    private final PreviewLine moving = new PreviewLine();

    private String tr(String key) {
        return this.texts.computeIfAbsent(key, x$0 -> I18n.get(x$0));
    }

    TextPreview(Rect bounds) {
        super(bounds);
    }

    static int sung(Look l) {
        return LyricText.sung(l);
    }

    static int highlight(Look l, Palette p) {
        return LyricText.highlight(l, p);
    }

    static int unsung(Look l) {
        return LyricText.unsung(l);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Session session = Session.get();
        PlaybackView v = session.view();
        Look look = session.look();
        Gui2D.scissor(g, 
            (int)Math.ceil(this.bounds.x()), (int)Math.ceil(this.bounds.y()), (int)Math.floor(this.bounds.right()), (int)Math.floor(this.bounds.bottom())
        );
        float horizon = this.bounds.y() + this.bounds.h() * 0.62F;
        Draw.gradient(g, new Rect(this.bounds.x(), this.bounds.y(), this.bounds.w(), horizon - this.bounds.y() + 16.0F), 16.0F, -14930091, -11841654, false);
        Draw.gradient(g, new Rect(this.bounds.x(), horizon, this.bounds.w(), this.bounds.bottom() - horizon), 16.0F, -14207444, -15195621, false);
        Draw.rounded(g, new Rect(this.bounds.x(), horizon - 1.0F, this.bounds.w(), 17.0F), 0.0F, -14207444);
        float k = look.sizePercent / 120.0F;
        float top = this.bounds.y() + 88.0F - 74.0F * k / 2.0F;
        Fonts.Face base = Fonts.of(look.font);
        int unsungArgb = Theme.alpha(unsung(look), look.unsungAlpha / 255.0F);
        if (v.words().length > 0) {
            this.moving.draw(g, this.sink, v, look, this.bounds.centerX(), top + 40.0F * k / 2.0F, 40.0F * k, this.bounds.w() - 48.0F, (int)this.bounds.w());
            this.single(g, base, look, v.palette(), this.subLine, v.next(), unsungArgb, top + 64.0F * k, 20.0F * k);
        } else {
            String first = v.next().isBlank() ? this.statusLine(v) : v.next();
            this.single(g, base, look, v.palette(), this.firstLine, first, unsungArgb, top + 40.0F * k / 2.0F, 40.0F * k);
        }

        String live = this.tr("lyrica.text.live");
        float pw = Draw.width(Fonts.Face.UI_BOLD, live, 11.0F) + 18.0F;
        Rect pill = new Rect(this.bounds.x() + 14.0F, this.bounds.y() + 12.0F, pw, 23.0F);
        Draw.rounded(g, pill, pill.h() / 2.0F, -1207301102);
        Draw.text(g, Fonts.Face.UI_BOLD, live, pill.x() + 9.0F, pill.centerY() - 5.5F, 11.0F, -12104);
        g.disableScissor();
    }

    private String statusLine(PlaybackView v) {
        return this.tr("lyrica.studio.status." + ViewText.status(v).name().toLowerCase(Locale.ROOT));
    }

    private void single(GuiGraphics g, Fonts.Face base, Look look, Palette p, TextPreview.Prepared cache, String text, int argb, float centerY, float size) {
        if (text != null && !text.isBlank()) {
            TextPreview.Prepared line = cache.of(text, look.allCaps, () -> text.strip().split("\\s+"));
            int[] colors = new int[line.raw.length];
            Arrays.fill(colors, argb);
            this.line(g, base, look, p, line, colors, centerY, size);
        }
    }

    private void line(GuiGraphics g, Fonts.Face base, Look look, Palette p, TextPreview.Prepared prepared, int[] colors, float centerY, float size) {
        String[] words = prepared.words;
        Fonts.Face face = StudioDraw.faceFor(base, prepared.joined);
        this.sink.g = g;
        float room = this.bounds.w() - 48.0F;
        float width = LyricText.width(this.sink, face, words, size, look.letterSpacing);
        if (width > room) {
            size *= room / width;
            width = LyricText.width(this.sink, face, words, size, look.letterSpacing);
        }

        float x = this.bounds.centerX() - width / 2.0F;
        float y = centerY - size / 2.0F;
        float space = LyricText.wordGap(this.sink, face, size, look.letterSpacing);
        float spacing = LyricText.spacing(size, look.letterSpacing);
        int glow = LyricText.highlight(look, p);

        for (int i = 0; i < words.length; i++) {
            LyricText.word(this.sink, face, words[i], x, y, size, spacing, colors[i], look.edge, glow);
            x += LyricText.wordWidth(this.sink, face, words[i], size, spacing) + space;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Prepared {
        private String source;
        private boolean caps;
        private String[] raw = new String[0];
        private String[] words = new String[0];
        private String joined = "";

        TextPreview.Prepared of(String text, boolean allCaps, Supplier<String[]> split) {
            if (this.source == null || allCaps != this.caps || !this.source.equals(text)) {
                this.source = text;
                this.caps = allCaps;
                this.raw = split.get();
                String whole = allCaps ? String.join(" ", this.raw) : "";
                this.words = new String[this.raw.length];

                for (int i = 0; i < this.raw.length; i++) {
                    this.words[i] = allCaps ? LyricText.upper(this.raw[i], whole) : this.raw[i];
                }

                this.joined = String.join(" ", this.words);
            }

            return this;
        }
    }
}
