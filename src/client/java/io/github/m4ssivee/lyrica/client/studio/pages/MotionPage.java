package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.Speed;
import io.github.m4ssivee.lyrica.core.motion.WordFill;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class MotionPage implements Page {
    private static final float CONTROLS_W = 320.0F;
    private static final float GAP = 20.0F;
    private static final float HEAD_H = 16.0F;
    private static final float TILE_H = 64.0F;
    private final String title;

    public MotionPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "motion";
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean showsSongCard() {
        return false;
    }

    private static Look look() {
        return Session.get().look();
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        Rect body = TextPage.heading(area, this.title, I18n.get("lyrica.motion.desc"), out);
        float leftW = body.w() - 20.0F - 320.0F;
        float x = body.x();
        String line = I18n.get("lyrica.motion.sample");
        String word = I18n.get("lyrica.motion.sampleWord");
        header(out, new Rect(x, body.y(), leftW, 16.0F), I18n.get("lyrica.motion.arrives"), DisabledReasons.ARRIVES);
        float bottomH = 86.0F;
        float gridY = body.y() + 16.0F + 10.0F;
        Rect grid = new Rect(x, gridY, leftW, body.bottom() - bottomH - 14.0F - gridY);
        Rect[] rows = grid.rows(2, 10.0F);
        Entrance[] entrances = Entrance.values();

        for (int i = 0; i < entrances.length; i++) {
            Entrance e = entrances[i];
            String key = "lyrica.motion.entrance." + e.name().toLowerCase(Locale.ROOT);
            out.add(
                new MotionCards.EntranceCard(
                        rows[i / 3].columns(3, 10.0F)[i % 3],
                        e,
                        I18n.get(key),
                        I18n.get(key + "_sub"),
                        line,
                        () -> look().entrance == e,
                        () -> TextControls.edit(look().entrance != e, l -> l.entrance = e)
                    )
                    .disabledWhen(DisabledReasons.ARRIVES)
            );
        }

        Rect[] halves = new Rect(x, body.bottom() - bottomH, leftW, bottomH).columns(2, 14.0F);
        out.add(new Label(new Rect(halves[0].x(), halves[0].y(), halves[0].w(), 16.0F), I18n.get("lyrica.motion.fill"), Fonts.Face.UI_BOLD, 13.0F, -789256));
        out.add(new Label(new Rect(halves[1].x(), halves[1].y(), halves[1].w(), 16.0F), I18n.get("lyrica.motion.leaves"), Fonts.Face.UI_BOLD, 13.0F, -789256));
        Rect[] fills = new Rect(halves[0].x(), halves[0].bottom() - 64.0F, halves[0].w(), 64.0F).columns(WordFill.values().length, 6.0F);
        WordFill[] fillKinds = WordFill.values();

        for (int i = 0; i < fillKinds.length; i++) {
            WordFill f = fillKinds[i];
            out.add(
                new MotionCards.Tile(
                        fills[i],
                        f,
                        null,
                        I18n.get("lyrica.motion.fill." + f.name().toLowerCase(Locale.ROOT)),
                        word,
                        () -> look().fill == f,
                        () -> TextControls.edit(look().fill != f, l -> l.fill = f)
                    )
                    .disabledWhen(DisabledReasons.MINIMAL)
            );
        }

        Rect[] exits = new Rect(halves[1].x(), halves[1].bottom() - 64.0F, halves[1].w(), 64.0F).columns(Exit.values().length, 6.0F);
        Exit[] exitKinds = Exit.values();

        for (int i = 0; i < exitKinds.length; i++) {
            Exit e = exitKinds[i];
            out.add(
                new MotionCards.Tile(
                        exits[i],
                        null,
                        e,
                        I18n.get("lyrica.motion.exit." + e.name().toLowerCase(Locale.ROOT)),
                        line,
                        () -> look().exit == e,
                        () -> TextControls.edit(look().exit != e, l -> l.exit = e)
                    )
                    .disabledWhen(DisabledReasons.MINIMAL)
            );
        }

        out.add(new MotionPage.Side(new Rect(body.right() - 320.0F, body.y(), 320.0F, body.h())));
    }

    private static void header(List<Widget> out, Rect r, String name, Supplier<String> reason) {
        out.add(new Label(r, name, Fonts.Face.UI_BOLD, 13.0F, -789256));
        out.add(new Label(r, () -> {
            String why = reason.get();
            return why == null ? "" : why;
        }, Fonts.Face.UI, 12.0F, -19569, Label.Align.RIGHT));
    }

    static String[] wrap(Fonts.Face face, String text, float size, float width) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        for (String w : text.split(" ")) {
            String next = cur.isEmpty() ? w : cur + " " + w;
            if (!cur.isEmpty() && Draw.width(face, next, size) > width) {
                lines.add(cur.toString());
                cur.setLength(0);
                cur.append(w);
            } else {
                cur.setLength(0);
                cur.append(next);
            }
        }

        if (!cur.isEmpty()) {
            lines.add(cur.toString());
        }

        return lines.toArray(String[]::new);
    }

    @Environment(EnvType.CLIENT)
    private static final class Side extends Panel {
        private static final float PAD = 16.0F;
        private static final float SEG_H = 40.0F;
        private static final float ROW_H = 40.0F;
        private static final float LINE_H = 16.0F;
        private final String speed = I18n.get("lyrica.motion.speed");
        private final String sway = I18n.get("lyrica.motion.sway");
        private final String stretchHelp = I18n.get("lyrica.motion.stretchHelp");
        private final String[] speedHelp;
        private final String[] swayHelp;
        private final float speedHelpY;
        private final float dividerY;
        private final float stretchHelpY;
        private final float swayY;
        private final float swayHelpY;

        Side(Rect bounds) {
            super(bounds, 16.0F, -15394521, Theme.white(0.07F));
            float x = bounds.x() + 16.0F;
            float w = bounds.w() - 32.0F;
            float y = bounds.y() + 16.0F;
            this.speedHelp = MotionPage.wrap(Fonts.Face.UI, I18n.get("lyrica.motion.speedHelp"), 12.0F, w);
            this.swayHelp = MotionPage.wrap(Fonts.Face.UI, I18n.get("lyrica.motion.swayHelp"), 12.0F, w);
            String calm = I18n.get("lyrica.motion.speed.calm");
            String follow = I18n.get("lyrica.motion.speed.follow");
            String snappy = I18n.get("lyrica.motion.speed.snappy");
            this.add(
                    new Segmented<>(
                        new Rect(x, y + 19.0F, w, 40.0F),
                        List.of(Speed.values()),
                        s -> s == Speed.CALM ? calm : (s == Speed.FOLLOW ? follow : snappy),
                        () -> MotionPage.look().speed,
                        s -> TextControls.edit(MotionPage.look().speed != s, l -> l.speed = s),
                        Segmented.Style.CHIPS
                    )
                )
                .disabledWhen(DisabledReasons.MINIMAL);
            this.speedHelpY = y + 19.0F + 40.0F + 6.0F;
            y = this.speedHelpY + this.speedHelp.length * 16.0F + 10.0F;
            this.dividerY = y;
            y += 7.0F;
            this.add(
                    new Toggle(
                        new Rect(x, y, w, 40.0F),
                        I18n.get("lyrica.motion.chorus"),
                        () -> MotionPage.look().chorusBig,
                        v -> TextControls.edit(MotionPage.look().chorusBig != v, l -> l.chorusBig = v)
                    )
                )
                .disabledWhen(DisabledReasons.MINIMAL);
            y += 40.0F;
            this.add(
                    new Toggle(
                        new Rect(x, y, w, 40.0F),
                        I18n.get("lyrica.motion.stretch"),
                        () -> MotionPage.look().stretch,
                        v -> TextControls.edit(MotionPage.look().stretch != v, l -> l.stretch = v)
                    )
                )
                .disabledWhen(DisabledReasons.MINIMAL);
            this.stretchHelpY = y + 40.0F - 6.0F;
            y += 48.0F;
            this.add(
                    new Toggle(
                        new Rect(x, y, w, 40.0F),
                        I18n.get("lyrica.motion.keywords"),
                        () -> MotionPage.look().keyWordsBig,
                        v -> TextControls.edit(MotionPage.look().keyWordsBig != v, l -> l.keyWordsBig = v)
                    )
                )
                .disabledWhen(DisabledReasons.MINIMAL);
            y += 44.0F;
            this.add(
                    new SurfacesControls.Stepper(
                        new Rect(x, y, w, 36.0F),
                        I18n.get("lyrica.motion.oldLines"),
                        0,
                        4,
                        () -> MotionPage.look().oldLinesKept,
                        v -> TextControls.edit(MotionPage.look().oldLinesKept != v, l -> l.oldLinesKept = v)
                    )
                )
                .disabledWhen(DisabledReasons.OLD_LINES);
            this.swayHelpY = bounds.bottom() - 16.0F - this.swayHelp.length * 16.0F + 2.0F;
            float segY = this.swayHelpY - 6.0F - 40.0F;
            this.swayY = segY - 19.0F;
            String off = I18n.get("lyrica.motion.sway.off");
            String gentle = I18n.get("lyrica.motion.sway.gentle");
            String lively = I18n.get("lyrica.motion.sway.lively");
            this.add(
                    new Segmented<>(
                        new Rect(x, segY, w, 40.0F),
                        List.of(0, 1, 2),
                        v -> v == 0 ? off : (v == 1 ? gentle : lively),
                        () -> MotionPage.look().sway,
                        v -> TextControls.edit(MotionPage.look().sway != v, l -> l.sway = v),
                        Segmented.Style.CHIPS
                    )
                )
                .disabledWhen(DisabledReasons.SWAY);
            float toggleY = this.swayY - 4.0F - 36.0F;
            float sliderY = toggleY - 42.0F;
            this.add(
                    new Slider(
                        new Rect(x, sliderY, w, 42.0F),
                        I18n.get("lyrica.motion.distance"),
                        6,
                        40,
                        () -> MotionPage.look().distance,
                        v -> TextControls.edit(MotionPage.look().distance != v, l -> l.distance = v),
                        v -> I18n.get("lyrica.motion.blocks", v)
                    )
                )
                .disabledWhen(DisabledReasons.ON_SCREEN);
            this.add(
                    new Toggle(
                        new Rect(x, toggleY, w, 36.0F),
                        I18n.get("lyrica.motion.move_closer"),
                        () -> MotionPage.look().moveCloser,
                        v -> TextControls.edit(MotionPage.look().moveCloser != v, l -> l.moveCloser = v)
                    )
                )
                .disabledWhen(DisabledReasons.ON_SCREEN);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            float x = this.bounds.x() + 16.0F;
            boolean minimal = DisabledReasons.MINIMAL.get() != null;
            int head = minimal ? Theme.fade(-789256, 0.4F) : -789256;
            int help = minimal ? Theme.fade(-5656899, 0.5F) : -5656899;
            Draw.text(g, Fonts.Face.UI_BOLD, this.speed, x, this.bounds.y() + 16.0F, 13.0F, head);

            for (int i = 0; i < this.speedHelp.length; i++) {
                Draw.text(g, Fonts.Face.UI, this.speedHelp[i], x, this.speedHelpY + i * 16.0F, 12.0F, help);
            }

            Draw.fill(g, x, this.dividerY, this.bounds.w() - 32.0F, 1.0F, Theme.white(0.08F));
            Draw.text(g, Fonts.Face.UI, this.stretchHelp, x, this.stretchHelpY, 11.5F, help);
            String swayOff = DisabledReasons.SWAY.get();
            Draw.text(g, Fonts.Face.UI_BOLD, this.sway, x, this.swayY, 13.0F, swayOff != null ? Theme.fade(-789256, 0.4F) : head);
            if (swayOff != null) {
                Draw.text(g, Fonts.Face.UI, swayOff, x, this.swayHelpY, 12.0F, -19569);
            } else {
                for (int i = 0; i < this.swayHelp.length; i++) {
                    Draw.text(g, Fonts.Face.UI, this.swayHelp[i], x, this.swayHelpY + i * 16.0F, 12.0F, help);
                }
            }
        }
    }
}
