package io.github.m4ssivee.lyrica.client.ui.dev;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.compat.InputScreen;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.compat.Input;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Card;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Swatches;
import io.github.m4ssivee.lyrica.client.ui.TextField;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Tooltip;
import io.github.m4ssivee.lyrica.core.ui.Fit;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import io.github.m4ssivee.lyrica.client.compat.FabricCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class WidgetGallery extends InputScreen {
    private static final int DIM = -1727460590;
    private static final int[] SWATCHES = new int[]{-34235, -789256, -10690074, -3607958, -6587393};
    private Panel root;
    private final Tooltip tooltip = new Tooltip();
    private Fit fit = Fit.of(1, 1);
    private String search = "";
    private boolean coverColors = true;
    private boolean allCaps;
    private int size = 120;
    private int intensity = 78;
    private String source = "built_in";
    private WidgetGallery.Edge edge = WidgetGallery.Edge.SHADOW;
    private int swatch = SWATCHES[0];
    private int card;

    private WidgetGallery() {
        super(Component.translatable("lyrica.gallery.title"));
    }

    public static void install() {
        if (Boolean.getBoolean("lyrica.dev")) {
            KeyMapping key = FabricCompat.registerKey(
                FabricCompat.keyMapping("key.lyrica.gallery", InputConstants.KEY_F8, "dev")
            );
            ClientTickEvents.END_CLIENT_TICK.register(client -> io.github.m4ssivee.lyrica.client.Guard.run("dev.gallery", () -> {
                while (key.consumeClick()) {
                    if (Mc.screen() == null) {
                        Mc.setScreen(new WidgetGallery());
                    }
                }
            }));
        }
    }

    private static String t(String key) {
        return I18n.get("lyrica.gallery." + key);
    }

    @Override
    protected void init() {
        this.fit = Fit.of(this.width, this.height);
        this.root = Panel.window(new Rect(52.0F, 36.0F, 1176.0F, 648.0F));
        this.root.add(new Label(new Rect(84.0F, 58.0F, 600.0F, 30.0F), t("title"), Fonts.Face.BOLD, 22.0F, -789256));
        this.root.add(new Label(new Rect(84.0F, 88.0F, 700.0F, 18.0F), t("subtitle"), Fonts.Face.UI, 13.0F, -5656899));
        float ax = 84.0F;
        float aw = 340.0F;
        this.caption(ax, 124.0F, "buttons");
        Rect[] buttons = new Rect(ax, 142.0F, aw, 44.0F).columns(3, 10.0F);
        this.root.add(new Button(buttons[0], t("try"), Button.Style.PRIMARY, () -> {})).tooltip(t("try_tip"));
        this.root.add(new Button(buttons[1], t("undo"), () -> {})).tooltip(t("undo_tip"));
        this.root.add(new Button(buttons[2], t("reset"), Button.Style.QUIET, () -> {}));
        this.caption(ax, 204.0F, "search");
        this.root.add(new TextField(new Rect(ax, 222.0F, aw, 44.0F), t("search_hint"), () -> this.search, sx -> this.search = sx));
        this.caption(ax, 284.0F, "toggles");
        this.root
            .add(new Toggle(new Rect(ax, 298.0F, aw, 40.0F), t("cover_colors"), () -> this.coverColors, v -> this.coverColors = v))
            .tooltip(t("cover_colors_tip"));
        this.root.add(new Toggle(new Rect(ax, 338.0F, aw, 40.0F), t("all_caps"), () -> this.allCaps, v -> this.allCaps = v));
        this.caption(ax, 396.0F, "sliders");
        this.root.add(new Slider(new Rect(ax, 416.0F, aw, 44.0F), t("size"), 50, 200, () -> this.size, v -> this.size = v, v -> v + "%"));
        this.root
            .add(
                new Slider(
                    new Rect(ax, 470.0F, aw, 44.0F),
                    t("intensity"),
                    0,
                    100,
                    () -> this.intensity,
                    v -> this.intensity = v,
                    v -> t(v < 34 ? "low" : (v < 67 ? "medium" : "high"))
                )
            );
        this.caption(ax, 532.0F, "shapes");
        float bx = 456.0F;
        float bw = 340.0F;
        this.caption(bx, 124.0F, "segmented");
        this.root
            .add(
                new Segmented<>(
                    new Rect(bx, 140.0F, 210.0F, 36.0F), List.of("built_in", "my_scenes"), WidgetGallery::t, () -> this.source, v -> this.source = v
                )
            );
        this.root
            .add(
                new Segmented<>(
                    new Rect(bx, 190.0F, bw, 44.0F),
                    List.of(WidgetGallery.Edge.values()),
                    e -> t(e.name().toLowerCase(Locale.ROOT)),
                    () -> this.edge,
                    v -> this.edge = v,
                    Segmented.Style.CHIPS
                )
            );
        this.caption(bx, 252.0F, "swatches");
        this.root.add(new Swatches(new Rect(bx, 270.0F, bw, 44.0F), SWATCHES, () -> this.swatch, v -> this.swatch = v));
        this.caption(bx, 332.0F, "cards");
        Rect[] cards = new Rect(bx, 350.0F, bw, 128.0F).columns(2, 10.0F);
        this.root
            .add(
                new Card(cards[0], t("bold"), t("bold_sub"), () -> this.card == 0, () -> this.card = 0)
                    .sample(Fonts.Face.BOLD, t("sample"), 26.0F)
                    .badge(t("active"))
            );
        this.root
            .add(
                new Card(cards[1], t("rounded"), t("rounded_sub"), () -> this.card == 1, () -> this.card = 1)
                    .sample(Fonts.Face.ROUNDED, t("sample"), 26.0F)
                    .badge(t("active"))
            );
        this.caption(bx, 496.0F, "sizes");
        float y = 514.0F;

        for (float s : new float[]{11.0F, 13.0F, 15.0F, 24.0F, 34.0F}) {
            Fonts.Face face = s < 15.0F ? Fonts.Face.UI : (s < 20.0F ? Fonts.Face.UI_BOLD : Fonts.Face.BOLD);
            String label = I18n.get("lyrica.gallery.size_line", (int)s);
            this.root.add(new Label(new Rect(bx, y, bw, s), label, face, s, -789256));
            y += s + 7.0F;
        }

        float cx = 828.0F;
        float cw = 360.0F;
        this.caption(cx, 124.0F, "faces");
        y = 142.0F;

        for (Fonts.Face face : Fonts.Face.values()) {
            String name = face.name().toLowerCase(Locale.ROOT);
            this.root.add(new Label(new Rect(cx, y, cw, 12.0F), t("face_" + name), Fonts.Face.UI_BOLD, 11.0F, -7235672));
            this.root.add(new Label(new Rect(cx, y + 16.0F, cw, 26.0F), t("face_sample"), face, 26.0F, -789256));
            y += 63.0F;
        }
    }

    private void caption(float x, float y, String key) {
        this.root.add(new Label(new Rect(x, y, 300.0F, 12.0F), t("caption_" + key), Fonts.Face.UI_BOLD, 11.0F, -7235672));
    }

    private double[] design(double x, double y) {
        return new double[]{this.fit.toDesignX(x), this.fit.toDesignY(y)};
    }

    @Override
    //? if >=26.1 {
    /*public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        Draw.blurBehind(g);
        g.fill(0, 0, this.width, this.height, -1727460590);
    }

    @Override
    //? if >=26.1 {
    /*public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        this.backgroundBeforeRender(g, mouseX, mouseY, delta);
        long now = Util.getMillis();
        Minecraft mc = Minecraft.getInstance();
        double[] m = this.design(mc.mouseHandler.getScaledXPos(mc.getWindow()), mc.mouseHandler.getScaledYPos(mc.getWindow()));
        Gui2D.push(g);
        Gui2D.translate(g, this.fit.offsetX(), this.fit.offsetY());
        Gui2D.scale(g, this.fit.scale(), this.fit.scale());
        this.root.render(g, m[0], m[1], now);
        this.drawShapes(g);
        this.tooltip.update(this.root.childAt(m[0], m[1]), now);
        this.tooltip.render(g, now);
        Gui2D.pop(g);
    }

    private void drawShapes(GuiGraphics g) {
        Draw.gradient(g, new Rect(84.0F, 550.0F, 340.0F, 50.0F), 18.0F, Theme.alpha(-34235, 0.45F), 1719165148, true);
        Draw.ring(g, new Rect(84.0F, 550.0F, 340.0F, 50.0F), 18.0F, 1.0F, Theme.white(0.09F));
        Draw.text(g, Fonts.Face.BOLD, t("gradient"), 100.0F, 566.0F, 17.0F, -789256);
        float x = 84.0F;

        for (float r : new float[]{4.0F, 8.0F, 12.0F, 16.0F, 22.0F}) {
            Draw.rounded(g, new Rect(x, 612.0F, 44.0F, 34.0F), r, -15394521);
            Draw.ring(g, new Rect(x, 612.0F, 44.0F, 34.0F), r, r < 10.0F ? 1.0F : 2.0F, -19569);
            x += 52.0F;
        }

        Draw.gradient(g, new Rect(x, 612.0F, 80.0F, 34.0F), 10.0F, -34235, -8692512, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double[] m = this.design(event.x(), event.y());
        return this.root.mouseClicked(m[0], m[1], event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        double[] m = this.design(event.x(), event.y());
        return this.root.mouseDragged(m[0], m[1], event.button()) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double[] m = this.design(event.x(), event.y());
        return this.root.mouseReleased(m[0], m[1], event.button()) || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        double[] m = this.design(x, y);
        return this.root.mouseScrolled(m[0], m[1], vertical) || super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return this.root.keyPressed(event.key(), Input.scancode(event), event.modifiers()) || super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return this.root.charTyped(event.codepoint(), Input.modifiers(event)) || super.charTyped(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Environment(EnvType.CLIENT)
    private enum Edge {
        SHADOW,
        OUTLINE,
        GLOW,
        NONE;
    }
}
