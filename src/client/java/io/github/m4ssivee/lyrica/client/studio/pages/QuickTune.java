package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.FontChoice;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class QuickTune extends Panel {
    private static final float PAD_X = 16.0F;
    private static final float PAD_Y = 14.0F;
    private static final float GAP = 12.0F;
    private static final float HEADER_H = 36.0F;
    private static final int[] FIXED = new int[]{15987960, 6087142, 13169258};
    private static final String[] FIXED_NAMES = new String[]{"white", "cyan", "lime"};
    private final String title;
    private final Rect body;
    private final float fontLabelY;
    private final float colorsLabelY;

    QuickTune(Rect bounds, String sceneName, StudioScreen.Nav nav) {
        super(bounds, 0.0F, 0, 0);
        this.title = I18n.get("lyrica.quick.title", sceneName);
        this.body = new Rect(bounds.x(), bounds.y() + 36.0F + 10.0F, bounds.w(), bounds.h() - 36.0F - 10.0F);
        float x = this.body.x() + 16.0F;
        float w = this.body.w() - 32.0F;
        float y = this.body.y() + 14.0F;
        this.add(
                new Slider(
                    new Rect(x, y, w, 42.0F),
                    I18n.get("lyrica.quick.size"),
                    50,
                    200,
                    () -> look().sizePercent,
                    v -> edit(look().sizePercent != v, l -> l.sizePercent = v),
                    v -> v + "%"
                )
            )
            .disabledWhen(DisabledReasons.MINIMAL);
        y += 54.0F;
        this.add(
                new Slider(
                    new Rect(x, y, w, 42.0F),
                    I18n.get("lyrica.quick.intensity"),
                    0,
                    100,
                    () -> look().showIntensity,
                    v -> edit(look().showIntensity != v, l -> l.showIntensity = v),
                    QuickTune::intensityName
                )
            )
            .disabledWhen(DisabledReasons.MINIMAL);
        y += 54.0F;
        this.add(new QuickTune.FontChips(new Rect(x, y + 22.0F, w, 44.0F)));
        y += 78.0F;
        this.add(new QuickTune.Colors(new Rect(x, y + 22.0F, w, 44.0F), () -> nav.open("text")));
        this.add(new Button(new Rect(x, this.body.bottom() - 14.0F - 44.0F, w, 44.0F), I18n.get("lyrica.quick.all", sceneName), () -> nav.open("text")));
        this.fontLabelY = this.body.y() + 14.0F + 108.0F;
        this.colorsLabelY = this.fontLabelY + 66.0F + 12.0F;
    }

    private static Look look() {
        return Session.get().look();
    }

    private static void edit(boolean changes, Consumer<Look> change) {
        if (changes) {
            Session.get().edit(change);
        }
    }

    static String intensityName(int v) {
        return I18n.get(v < 34 ? "lyrica.quick.low" : (v < 67 ? "lyrica.quick.medium" : "lyrica.quick.high"));
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Fonts.Face face = StudioDraw.faceFor(Fonts.Face.BOLD, this.title);
        Draw.text(g, face, StudioDraw.ellipsize(face, this.title, 17.0F, this.bounds.w()), this.bounds.x(), this.bounds.y() + 18.0F - 8.5F, 17.0F, -789256);
        Draw.rounded(g, this.body, 16.0F, -15394521);
        Draw.ring(g, this.body, 16.0F, 1.0F, Theme.white(0.07F));
        float x = this.body.x() + 16.0F;
        float right = this.body.right() - 16.0F;
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.quick.font"), x, this.fontLabelY + 1.5F, 13.0F, -789256);
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.quick.colors"), x, this.colorsLabelY + 1.5F, 13.0F, -789256);
        String which = colorName(look());
        Draw.text(g, Fonts.Face.UI, which, right - Draw.width(Fonts.Face.UI, which, 13.0F), this.colorsLabelY + 1.5F, 13.0F, -5656899);
        super.render(g, mx, my, nowMs);
    }

    private static String colorName(Look l) {
        if (l.colorsFromCover) {
            return I18n.get("lyrica.quick.from_cover");
        }

        for (int i = 0; i < FIXED.length; i++) {
            if (FIXED[i] == (l.highlightColor & 16777215)) {
                return I18n.get("lyrica.quick." + FIXED_NAMES[i]);
            }
        }

        return I18n.get("lyrica.quick.own");
    }

    @Environment(EnvType.CLIENT)
    private static final class Colors extends Widget {
        private static final float D = 44.0F;
        private static final float GAP = 8.0F;
        private final Runnable more;
        private final Anim[] hovers = new Anim[5];
        private final Anim[] chosen = new Anim[4];
        private int over = -1;

        Colors(Rect bounds, Runnable more) {
            super(bounds);
            this.more = more;

            for (int i = 0; i < 5; i++) {
                this.hovers[i] = new Anim(0.0F);
            }

            for (int i = 0; i < 4; i++) {
                this.chosen[i] = new Anim(selected(i) ? 1.0F : 0.0F);
            }
        }

        private Rect chip(int i) {
            return new Rect(this.bounds.x() + i * 52.0F, this.bounds.y(), 44.0F, 44.0F);
        }

        private static boolean selected(int i) {
            Look l = QuickTune.look();
            return i == 0 ? l.colorsFromCover : !l.colorsFromCover && (l.highlightColor & 16777215) == QuickTune.FIXED[i - 1];
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            this.over = -1;

            for (int i = 0; i < 5; i++) {
                Rect c = this.chip(i);
                boolean in = c.contains(mx, my);
                if (in) {
                    this.over = i;
                }

                this.hovers[i].target(in ? 1.0F : 0.0F);
                float h = this.hovers[i].get(nowMs);
                if (i == 4) {
                    Draw.rounded(g, c, 22.0F, Theme.white(0.06F * h));
                    StudioDraw.dashed(g, c, 22.0F, 2.0F, Theme.white(0.4F + 0.3F * h));
                    Draw.rounded(g, new Rect(c.centerX() - 1.0F, c.centerY() - 7.0F, 2.0F, 14.0F), 1.0F, -789256);
                    Draw.rounded(g, new Rect(c.centerX() - 7.0F, c.centerY() - 1.0F, 14.0F, 2.0F), 1.0F, -789256);
                } else {
                    this.chosen[i].target(selected(i) ? 1.0F : 0.0F);
                    float sel = this.chosen[i].get(nowMs);
                    Rect r = c.inset(-1.5F * h * (1.0F - sel));
                    if (i == 0) {
                        coverDisc(g, r);
                    } else {
                        Draw.rounded(g, r, r.w() / 2.0F, 0xFF000000 | QuickTune.FIXED[i - 1]);
                    }

                    if (sel > 0.0F) {
                        Draw.ring(g, r, r.w() / 2.0F, 3.0F, Theme.alpha(16777215, sel));
                    }
                }
            }
        }

        private static void coverDisc(GuiGraphics g, Rect r) {
            int from = -34235;
            int to = -8692512;
            Draw.rounded(g, r, r.w() / 2.0F, Theme.mix(from, to, 0.5F));
            Rect in = r.inset(1.0F);
            float rad = in.w() / 2.0F;
            float cx = in.centerX();
            float cy = in.centerY();
            double ax = Math.sin(Math.toRadians(140.0));
            double ay = -Math.cos(Math.toRadians(140.0));
            double span = in.w() * Math.abs(ax) + in.h() * Math.abs(ay);

            for (float y = in.y(); y < in.bottom(); y++) {
                float dy = y + 0.5F - cy;
                float half = (float)Math.sqrt(Math.max(0.0F, rad * rad - dy * dy));
                if (!(half < 0.5F)) {
                    float x0 = cx - half;
                    float x1 = cx + half;
                    float t0 = (float)(((x0 - cx) * ax + dy * ay) / span + 0.5);
                    float t1 = (float)(((x1 - cx) * ax + dy * ay) / span + 0.5);
                    Draw.gradient(g, new Rect(x0, y, x1 - x0, 1.25F), 0.0F, Theme.mix(from, to, t0), Theme.mix(from, to, t1), true);
                }
            }
        }

        @Override
        public String tooltip() {
            return this.over == 0 ? I18n.get("lyrica.quick.cover_tip") : (this.over == 4 ? I18n.get("lyrica.quick.more_tip") : null);
        }

        @Override
        public boolean contains(double mx, double my) {
            for (int i = 0; i < 5; i++) {
                if (this.chip(i).contains(mx, my)) {
                    return true;
                }
            }

            return false;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != InputConstants.MOUSE_BUTTON_LEFT) {
                return false;
            }

            for (int i = 0; i < 5; i++) {
                if (this.chip(i).contains(mx, my)) {
                    if (i == 0) {
                        QuickTune.edit(!QuickTune.look().colorsFromCover, l -> l.colorsFromCover = true);
                    } else if (i == 4) {
                        this.more.run();
                    } else {
                        int c = QuickTune.FIXED[i - 1];
                        QuickTune.edit(!selected(i), l -> {
                            l.colorsFromCover = false;
                            l.highlightColor = c;
                        });
                    }

                    return true;
                }
            }

            return false;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class FontChips extends Widget {
        private static final List<FontChoice> CHOICES = List.of(FontChoice.BOLD, FontChoice.MINECRAFT, FontChoice.HANDWRITTEN);
        private static final Fonts.Face[] FACES = new Fonts.Face[]{Fonts.Face.BOLD, Fonts.Face.MINECRAFT, Fonts.Face.HANDWRITTEN};
        private static final float[] SIZES = new float[]{14.0F, 12.0F, 18.0F};
        private static final String[] KEYS = new String[]{"lyrica.quick.bold", "lyrica.quick.minecraft", "lyrica.quick.handwritten"};
        private final Anim[] chosen = new Anim[3];
        private final Anim[] hovers = new Anim[3];

        FontChips(Rect bounds) {
            super(bounds);

            for (int i = 0; i < 3; i++) {
                this.chosen[i] = new Anim(QuickTune.look().font == CHOICES.get(i) ? 1.0F : 0.0F);
                this.hovers[i] = new Anim(0.0F);
            }
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            Rect[] cells = this.bounds.columns(3, 6.0F);
            FontChoice current = QuickTune.look().font;

            for (int i = 0; i < 3; i++) {
                Rect c = cells[i];
                this.chosen[i].target(current == CHOICES.get(i) ? 1.0F : 0.0F);
                this.hovers[i].target(c.contains(mx, my) ? 1.0F : 0.0F);
                float sel = this.chosen[i].get(nowMs);
                float h = this.hovers[i].get(nowMs);
                Draw.rounded(g, c, 10.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.12F), sel));
                Draw.ring(g, c, 10.0F, 2.0F, Theme.mix(Theme.white(0.1F + 0.1F * h), -34235, sel));
                String s = I18n.get(KEYS[i]);
                float width = Draw.width(FACES[i], s, SIZES[i]);
                float size = width <= c.w() - 12.0F ? SIZES[i] : SIZES[i] * (c.w() - 12.0F) / width;
                Draw.text(g, FACES[i], s, c.centerX() - Draw.width(FACES[i], s, size) / 2.0F, c.centerY() - size / 2.0F, size, -789256);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                Rect[] cells = this.bounds.columns(3, 6.0F);

                for (int i = 0; i < 3; i++) {
                    FontChoice f = CHOICES.get(i);
                    if (cells[i].contains(mx, my)) {
                        QuickTune.edit(QuickTune.look().font != f, l -> l.font = f);
                    }
                }

                return true;
            } else {
                return false;
            }
        }
    }
}
