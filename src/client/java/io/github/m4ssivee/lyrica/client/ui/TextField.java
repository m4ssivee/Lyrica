package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.Input;
import io.github.m4ssivee.lyrica.core.Utf16;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public class TextField extends Widget {
    private static final float SIZE = 14.0F;
    private static final float RADIUS = 12.0F;
    private static final float TEXT_LEFT = 40.0F;
    private static final float PAD_RIGHT = 14.0F;
    private static final int MAX_LENGTH = 128;
    private final String placeholder;
    private final Supplier<String> get;
    private final Consumer<String> set;
    private final Anim focus = new Anim(0.0F);
    private int caret;
    private float scroll;
    private long caretMovedMs;

    public TextField(Rect bounds, String placeholder, Supplier<String> get, Consumer<String> set) {
        super(bounds);
        this.placeholder = placeholder;
        this.get = get;
        this.set = set;
        this.caret = get.get().length();
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        this.focus.target(this.focused ? 1.0F : 0.0F);
        float f = this.focus.get(nowMs);
        Draw.rounded(g, this.bounds, 12.0F, Theme.white(0.05F + 0.02F * h));
        Draw.ring(g, this.bounds, 12.0F, 1.0F, Theme.mix(Theme.white(0.08F + 0.06F * h), Theme.alpha(-34235, 0.7F), f));
        drawMagnifier(g, this.bounds.x() + 15.0F, this.bounds.centerY() - 7.0F, Theme.mix(-5656899, -19569, f));
        String text = this.get.get();
        this.caret = Math.max(0, Math.min(this.caret, text.length()));
        float left = this.bounds.x() + 40.0F;
        float visible = this.bounds.right() - 14.0F - left;
        float ty = this.bounds.centerY() - 7.0F;
        if (text.isEmpty()) {
            Draw.text(g, Fonts.Face.UI, this.placeholder, left, ty, 14.0F, -5656899);
            this.scroll = 0.0F;
        } else {
            float caretX = Draw.width(Fonts.Face.UI, text.substring(0, this.caret), 14.0F);
            this.scroll = Math.max(caretX - visible + 2.0F, Math.min(this.scroll, caretX));
            this.scroll = Math.max(0.0F, this.scroll);
            Gui2D.scissor(g, (int)Math.floor(left), (int)Math.floor(this.bounds.y()), (int)Math.ceil(left + visible), (int)Math.ceil(this.bounds.bottom()));
            Draw.text(g, Fonts.Face.UI, text, left - this.scroll, ty, 14.0F, -789256);
            g.disableScissor();
        }

        boolean blinkOn = (nowMs - this.caretMovedMs) / 530L % 2L == 0L;
        if (this.focused && blinkOn) {
            float cx = left - this.scroll + (text.isEmpty() ? 0.0F : Draw.width(Fonts.Face.UI, text.substring(0, this.caret), 14.0F));
            Draw.rounded(g, new Rect(cx, this.bounds.centerY() - 9.0F, 1.5F, 18.0F), 0.75F, -19569);
        }
    }

    private static void drawMagnifier(GuiGraphics g, float x, float y, int color) {
        Draw.ring(g, new Rect(x, y, 10.5F, 10.5F), 5.25F, 1.7F, color);
        Gui2D.push(g);
        Gui2D.translate(g, x + 9.0F, y + 9.0F);
        Gui2D.rotate(g, (float) (Math.PI / 4));
        Draw.rounded(g, new Rect(-0.2F, -0.85F, 5.6F, 1.7F), 0.85F, color);
        Gui2D.pop(g);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.contains(mx, my)) {
            return false;
        }

        String text = this.get.get();
        float x = (float)mx - (this.bounds.x() + 40.0F) + this.scroll;
        int best = text.length();

        for (int i = 0; i <= text.length(); i++) {
            if (Draw.width(Fonts.Face.UI, text.substring(0, i), 14.0F) >= x) {
                float prev = i == 0 ? 0.0F : Draw.width(Fonts.Face.UI, text.substring(0, i - 1), 14.0F);
                float here = Draw.width(Fonts.Face.UI, text.substring(0, i), 14.0F);
                best = x - prev < here - x && i > 0 ? i - 1 : i;
                break;
            }
        }

        this.moveCaret(best);
        return true;
    }

    @Override
    public boolean charTyped(int codepoint, int modifiers) {
        if (this.focused && !Character.isISOControl(codepoint)) {
            this.insert(new String(Character.toChars(codepoint)));
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (!this.focused) {
            return false;
        }

        String text = this.get.get();
        boolean shortcut = (modifiers & Input.SHORTCUT) != 0;
        switch (key) {
            case InputConstants.KEY_V:
                if (!shortcut) {
                    return false;
                }

                this.insert(Minecraft.getInstance().keyboardHandler.getClipboard().replaceAll("[\\r\\n\\t]", " "));
                break;
            case InputConstants.KEY_ESCAPE:
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER:
                this.setFocused(false);
                break;
            case InputConstants.KEY_BACKSPACE:
                if (this.caret > 0) {
                    int from = text.offsetByCodePoints(this.caret, -1);
                    this.set.accept(text.substring(0, from) + text.substring(this.caret));
                    this.moveCaret(from);
                }
                break;
            case InputConstants.KEY_DELETE:
                if (this.caret < text.length()) {
                    this.set.accept(text.substring(0, this.caret) + text.substring(text.offsetByCodePoints(this.caret, 1)));
                    this.moveCaret(this.caret);
                }
                break;
            case InputConstants.KEY_RIGHT:
                this.moveCaret(this.caret < text.length() ? text.offsetByCodePoints(this.caret, 1) : this.caret);
                break;
            case InputConstants.KEY_LEFT:
                this.moveCaret(this.caret > 0 ? text.offsetByCodePoints(this.caret, -1) : 0);
                break;
            case InputConstants.KEY_HOME:
                this.moveCaret(0);
                break;
            case InputConstants.KEY_END:
                this.moveCaret(text.length());
                break;
            default:
                return false;
        }

        return true;
    }

    private void insert(String s) {
        String text = this.get.get();
        int room = 128 - text.length();
        if (room > 0) {
            String add = Utf16.clip(Utf16.stripLoneSurrogates(s), Math.max(0, room));
            this.set.accept(text.substring(0, this.caret) + add + text.substring(this.caret));
            this.moveCaret(this.caret + add.length());
        }
    }

    private void moveCaret(int to) {
        this.caret = to;
        this.caretMovedMs = Util.getMillis();
    }
}
