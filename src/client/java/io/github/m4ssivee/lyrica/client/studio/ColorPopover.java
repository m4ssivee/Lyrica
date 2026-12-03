package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.Input;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class ColorPopover extends Widget {
    private static final int[] PRESETS = new int[]{
        16777215, 16774368, 16742981, 16757647, 16770669, 13169258, 6019468, 6087142, 5231103, 10980346, 16740270, 16731486
    };
    private static final float W = 236.0F;
    private static final float PAD = 14.0F;
    private static final float CHIP = 28.0F;
    private static final float CHIP_GAP = 8.0F;
    private static final float FIELD_H = 32.0F;
    private static final float SLIDER_H = 42.0F;
    private static final float LIMIT_BOTTOM = 661.0F;
    private final Anim[] hovers = new Anim[PRESETS.length];
    private final Anim shown = new Anim(0.0F);
    private ColorPopover.Target target;
    private Slider opacity;
    private String hex = "";
    private boolean typing;
    private long caretMovedMs;

    public ColorPopover() {
        super(new Rect(0.0F, 0.0F, 0.0F, 0.0F));

        for (int i = 0; i < this.hovers.length; i++) {
            this.hovers[i] = new Anim(0.0F);
        }
    }

    private static Look look() {
        return Session.get().look();
    }

    public boolean isOpen() {
        return this.target != null;
    }

    public ColorPopover.Target target() {
        return this.target;
    }

    public void open(ColorPopover.Target t, Rect anchor) {
        this.target = t;
        float h = 143.0F + (t.opacity() ? 52.0F : 0.0F) + 14.0F;
        float y = Math.min(anchor.centerY() - 40.0F, 661.0F - h);
        this.bounds = new Rect(anchor.x() - 30.0F - 236.0F, y, 236.0F, h);
        this.hex = String.format(Locale.ROOT, "%06X", t.get().applyAsInt(look()) & 16777215);
        this.typing = false;
        this.opacity = !t.opacity()
            ? null
            : new Slider(
                new Rect(this.bounds.x() + 14.0F, this.bounds.bottom() - 14.0F - 42.0F, 208.0F, 42.0F),
                I18n.get("lyrica.text.opacity"),
                0,
                255,
                () -> look().unsungAlpha,
                v -> edit(look().unsungAlpha != v, l -> l.unsungAlpha = v),
                v -> Math.round(v * 100 / 255.0F) + "%"
            );
        this.shown.snap(0.0F);
        this.shown.target(1.0F);
    }

    public void close() {
        this.target = null;
        this.typing = false;
    }

    private static void edit(boolean changes, Consumer<Look> change) {
        if (changes) {
            Session.get().edit(change);
        }
    }

    private void choose(int rgb) {
        ColorPopover.Target t = this.target;
        Look l = look();
        edit(l.colorsFromCover || (t.get().applyAsInt(l) & 16777215) != rgb, x -> {
            x.colorsFromCover = false;
            t.set().accept(x, rgb);
        });
        this.hex = String.format(Locale.ROOT, "%06X", rgb);
    }

    private Rect chip(int i) {
        float x = this.bounds.x() + 14.0F + i % 6 * 36.0F;
        float y = this.bounds.y() + 14.0F + 13.0F + 10.0F + i / 6 * 36.0F;
        return new Rect(x, y, 28.0F, 28.0F);
    }

    private Rect field() {
        return new Rect(this.bounds.x() + 14.0F, this.bounds.y() + 14.0F + 13.0F + 10.0F + 56.0F + 8.0F + 10.0F, 208.0F, 32.0F);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        if (this.target != null) {
            Gui2D.nextStratum(g);
            float a = this.shown.get(nowMs);
            Draw.rounded(g, new Rect(this.bounds.x(), this.bounds.y() + 4.0F, this.bounds.w(), this.bounds.h()), 14.0F, Theme.alpha(0, 0.35F * a));
            Draw.rounded(g, this.bounds, 14.0F, Theme.fade(-15065555, a));
            Draw.ring(g, this.bounds, 14.0F, 1.0F, Theme.white(0.12F * a));
            Draw.text(g, Fonts.Face.UI_BOLD, this.target.label(), this.bounds.x() + 14.0F, this.bounds.y() + 14.0F, 13.0F, Theme.fade(-789256, a));
            Look l = look();
            int current = l.colorsFromCover ? -1 : this.target.get().applyAsInt(l) & 16777215;

            for (int i = 0; i < PRESETS.length; i++) {
                Rect c = this.chip(i);
                this.hovers[i].target(c.contains(mx, my) ? 1.0F : 0.0F);
                Rect r = c.inset(-1.5F * this.hovers[i].get(nowMs));
                Draw.rounded(g, r, r.w() / 2.0F, Theme.fade(0xFF000000 | PRESETS[i], a));
                Draw.ring(g, r, r.w() / 2.0F, 1.0F, Theme.white(0.18F * a));
                if (PRESETS[i] == current) {
                    Draw.ring(g, r.inset(-3.0F), (r.w() + 6.0F) / 2.0F, 2.0F, Theme.fade(-1, a));
                }
            }

            Rect f = this.field();
            Draw.rounded(g, f, 10.0F, Theme.white(0.06F * a));
            Draw.ring(g, f, 10.0F, 1.0F, this.typing ? Theme.alpha(-34235, 0.7F * a) : Theme.white(0.1F * a));
            Rect sw = new Rect(f.x() + 6.0F, f.y() + 6.0F, f.h() - 12.0F, f.h() - 12.0F);
            boolean valid = this.hex.length() == 6;
            Draw.rounded(g, sw, 5.0F, valid ? Theme.fade(0xFF000000 | Integer.parseInt(this.hex, 16), a) : Theme.white(0.1F * a));
            float tx = sw.right() + 10.0F;
            Draw.text(g, Fonts.Face.UI, "#", tx, f.centerY() - 6.5F, 13.0F, Theme.fade(-5656899, a));
            tx += Draw.width(Fonts.Face.UI, "#", 13.0F) + 2.0F;
            Draw.text(g, Fonts.Face.UI, this.hex, tx, f.centerY() - 6.5F, 13.0F, Theme.fade(-789256, a));
            if (this.typing && (nowMs - this.caretMovedMs) / 530L % 2L == 0L) {
                float cx = tx + Draw.width(Fonts.Face.UI, this.hex, 13.0F) + 1.0F;
                Draw.rounded(g, new Rect(cx, f.centerY() - 8.0F, 1.5F, 16.0F), 0.75F, -19569);
            }

            String hint = I18n.get("lyrica.text.hex");
            Draw.text(g, Fonts.Face.UI, hint, f.right() - 10.0F - Draw.width(Fonts.Face.UI, hint, 11.0F), f.centerY() - 5.5F, 11.0F, Theme.fade(-5656899, a));
            if (this.opacity != null) {
                this.opacity.render(g, mx, my, nowMs);
            }
        }
    }

    @Override
    public boolean contains(double mx, double my) {
        return this.target != null && this.bounds.contains(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (this.target == null) {
            return false;
        }

        if (!this.bounds.contains(mx, my)) {
            this.close();
            return true;
        }

        this.typing = this.field().contains(mx, my);
        this.caretMovedMs = Util.getMillis();

        for (int i = 0; i < PRESETS.length && button == InputConstants.MOUSE_BUTTON_LEFT; i++) {
            if (this.chip(i).contains(mx, my)) {
                this.choose(PRESETS[i]);
            }
        }

        if (this.opacity != null) {
            this.opacity.mouseClicked(mx, my, button);
        }

        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        return this.opacity != null && this.target != null && this.opacity.mouseDragged(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return this.opacity != null && this.opacity.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        return this.target != null && this.opacity != null && this.opacity.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean charTyped(int codepoint, int modifiers) {
        if (this.target != null && this.typing) {
            if (isHexDigit(codepoint)) {
                this.hex = (this.hex.length() == 6 ? "" : this.hex) + Character.toUpperCase((char)codepoint);
                this.caretMovedMs = Util.getMillis();
                if (this.hex.length() == 6) {
                    this.choose(Integer.parseInt(this.hex, 16));
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private static boolean isHexDigit(int c) {
        return c >= 48 && c <= 57 || c >= 97 && c <= 102 || c >= 65 && c <= 70;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (this.target == null) {
            return false;
        }

        switch (key) {
            case InputConstants.KEY_V:
                boolean shortcut = (modifiers & Input.SHORTCUT) != 0;
                if (!this.typing || !shortcut) {
                    return this.typing;
                }

                String pasted = Minecraft.getInstance().keyboardHandler.getClipboard().strip();
                if (pasted.startsWith("#")) {
                    pasted = pasted.substring(1);
                }

                if (pasted.length() == 6 && pasted.chars().allMatch(ColorPopover::isHexDigit)) {
                    this.choose(Integer.parseInt(pasted, 16));
                    this.caretMovedMs = Util.getMillis();
                }
                break;
            case InputConstants.KEY_ESCAPE:
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER:
                this.close();
                break;
            case InputConstants.KEY_BACKSPACE:
                if (this.typing && !this.hex.isEmpty()) {
                    this.hex = this.hex.substring(0, this.hex.length() - 1);
                    this.caretMovedMs = Util.getMillis();
                }
                break;
            default:
                return this.typing;
        }

        return true;
    }

    @Environment(EnvType.CLIENT)
    public record Target(String label, ToIntFunction<Look> get, ObjIntConsumer<Look> set, boolean opacity) {
    }
}
