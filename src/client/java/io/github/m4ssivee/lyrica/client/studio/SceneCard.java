package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Scene;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class SceneCard extends Widget {
    private static final float RADIUS = 16.0F;
    private static final float BORDER = 2.0F;
    private static final float CAPTION_H = 52.0F;
    private static final float PAD_X = 12.0F;
    private static final int HOVER_FILL = -14933710;
    private final Scene scene;
    private final boolean active;
    private final String description;
    private final Runnable onClick;
    private final Runnable onDelete;
    private final Anim deleteHover = new Anim(0.0F);
    private boolean overDelete;

    public SceneCard(Rect bounds, Scene scene, boolean active, Runnable onClick, Runnable onDelete) {
        super(bounds);
        this.scene = scene;
        this.active = active;
        this.onClick = onClick;
        this.onDelete = onDelete;
        this.description = scene.builtIn() ? I18n.get("lyrica.scenes.desc." + scene.id()) : I18n.get("lyrica.scenes.desc.custom", kindName(scene.kind()));
    }

    private static String kindName(SceneKind kind) {
        String n = kind.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private Rect preview() {
        return new Rect(this.bounds.x() + 2.0F, this.bounds.y() + 2.0F, this.bounds.w() - 4.0F, this.bounds.h() - 4.0F - 52.0F);
    }

    private Rect deleteBox() {
        return new Rect(this.bounds.right() - 8.0F - 24.0F, this.bounds.y() + 8.0F, 24.0F, 24.0F);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        Draw.rounded(g, this.bounds, 16.0F, Theme.mix(-15394521, -14933710, h));
        Rect p = this.preview();
        Gui2D.scissor(g, (int)Math.ceil(p.x()), (int)Math.ceil(p.y()), (int)Math.floor(p.right()), (int)Math.floor(p.bottom()));
        drawPreview(g, this.scene, p);
        g.disableScissor();
        Draw.ring(g, this.bounds, 16.0F, 2.0F, this.active ? -34235 : Theme.white(0.08F + 0.1F * h));
        float textW = this.bounds.w() - 24.0F;
        Fonts.Face nameFace = StudioDraw.faceFor(Fonts.Face.UI_BOLD, this.scene.name());
        Draw.text(
            g, nameFace, StudioDraw.ellipsize(nameFace, this.scene.name(), 14.0F, textW), this.bounds.x() + 12.0F, p.bottom() + 9.0F + 1.5F, 14.0F, -789256
        );
        Fonts.Face descFace = StudioDraw.faceFor(Fonts.Face.UI, this.description);
        float size = fitSize(descFace, this.description, 11.5F, 10.0F, textW);
        Draw.text(
            g,
            descFace,
            StudioDraw.ellipsize(descFace, this.description, size, textW),
            this.bounds.x() + 12.0F,
            p.bottom() + 9.0F + 17.0F + 2.0F + (14.0F - size) / 2.0F,
            size,
            -5656899
        );
        float pillRight = this.bounds.right() - 8.0F;
        if (this.onDelete != null) {
            Rect d = this.deleteBox();
            this.overDelete = d.contains(mx, my);
            this.deleteHover.target(this.overDelete ? 1.0F : 0.0F);
            float dh = this.deleteHover.get(nowMs);
            Draw.rounded(g, d, 12.0F, Theme.mix(-1946157056, -423610069, dh));
            StudioDraw.icon(g, StudioDraw.Icon.CLOSE, d.centerX() - 5.0F, d.centerY() - 5.0F, 10.0F, -789256);
            pillRight = d.x() - 6.0F;
        }

        if (this.active) {
            String label = I18n.get("lyrica.scenes.active");
            float w = Draw.width(Fonts.Face.UI_BOLD, label, 10.5F) + 14.0F;
            Rect pill = new Rect(pillRight - w, this.bounds.y() + 8.0F + (this.onDelete != null ? 2.5F : 0.0F), w, 19.0F);
            Draw.rounded(g, pill, pill.h() / 2.0F, -34235);
            Draw.text(g, Fonts.Face.UI_BOLD, label, pill.x() + 7.0F, pill.centerY() - 5.25F, 10.5F, -15069946);
        }
    }

    static float fitSize(Fonts.Face face, String s, float max, float min, float width) {
        float w = Draw.width(face, s, max);
        return w <= width ? max : Math.max(min, max * width / w);
    }

    private static void drawPreview(GuiGraphics g, Scene scene, Rect p) {
        Rect full = new Rect(p.x(), p.y(), p.w(), p.h() + 16.0F);
        float r = 14.0F;
        boolean own = scene.look() != null && !scene.look().colorsFromCover;
        int big = own ? 0xFF000000 | scene.look().sungColor : -1;
        switch (scene.kind()) {
            case STAGE:
                Draw.rounded(g, full, r, -14009808);
                Draw.gradient(g, new Rect(p.x(), p.y(), p.w(), p.h() * 0.72F + r), r, -14535588, -10659180, false);
                Draw.rounded(g, new Rect(p.x(), p.y() + p.h() * 0.72F, p.w(), p.h() * 0.28F + 1.0F), 0.0F, -14009808);
                centered(g, Fonts.Face.BOLD, I18n.get("lyrica.scenes.preview.stage_big"), p, p.y() + p.h() * 0.22F + 2.0F, 17.0F, big);
                centered(
                    g,
                    Fonts.Face.UI,
                    I18n.get("lyrica.scenes.preview.stage_small"),
                    p,
                    p.y() + p.h() * 0.5F + 1.5F,
                    10.5F,
                    own ? Theme.alpha(0xFF000000 | scene.look().highlightColor, 0.9F) : Theme.white(0.65F)
                );
                break;
            case GRAFFITI:
                Draw.rounded(g, full, r, -12959925);

                for (float x = p.x() + 22.0F; x < p.right(); x += 22.0F) {
                    Draw.rounded(g, new Rect(x, p.y(), 1.0F, p.h()), 0.0F, 603979776);
                }

                for (float y = p.bottom() - 22.0F; y > p.y(); y -= 22.0F) {
                    Draw.rounded(g, new Rect(p.x(), y, p.w(), 1.0F), 0.0F, 603979776);
                }

                tilted(g, I18n.get("lyrica.scenes.preview.graffiti_big"), p.x() + 14.0F, p.y() + p.h() * 0.18F + 2.0F, 19.0F, -19569, -3.0F);
                tilted(g, I18n.get("lyrica.scenes.preview.graffiti_small"), p.x() + 86.0F, p.y() + p.h() * 0.46F + 2.0F, 15.0F, -1, 2.0F);
                break;
            case CINEMA:
                Draw.rounded(g, full, r, -16777216);
                Draw.rounded(g, new Rect(p.x(), p.y() + p.h() * 0.12F, p.w(), p.h() * 0.76F), 0.0F, -14472124);
                float bottom = p.bottom() - 0.16F * p.w();
                centered(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.scenes.preview.cinema"), p, bottom - 14.0F + 1.25F, 11.5F, -789256);
                break;
            case KINETIC:
                Draw.gradient(g, full, r, -15459796, -13950128, false);
                Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.scenes.preview.kinetic_big"), p.x() + 12.0F, p.y() + p.h() * 0.14F + 0.5F, 26.0F, -1);
                String by = I18n.get("lyrica.scenes.preview.kinetic_small");
                Draw.text(
                    g,
                    Fonts.Face.BOLD,
                    by,
                    p.right() - 12.0F - Draw.width(Fonts.Face.BOLD, by, 26.0F),
                    p.bottom() - p.h() * 0.14F - 24.7F + 0.5F,
                    26.0F,
                    -34235
                );
                break;
            case REMIX:
                Draw.gradient(g, full, r, -14535588, -10659180, false);
                Rect wall = new Rect(p.x() + p.w() * 0.4F, p.y() + p.h() * 0.44F, p.w() * 0.6F, p.h() * 0.56F + r);
                Draw.rounded(g, wall, 0.0F, -12959925);

                for (float x = wall.x() + 18.0F; x < wall.right(); x += 18.0F) {
                    Draw.rounded(g, new Rect(x, wall.y(), 1.0F, wall.h()), 0.0F, 603979776);
                }

                for (float y = wall.y() + 14.0F; y < p.bottom(); y += 14.0F) {
                    Draw.rounded(g, new Rect(wall.x(), y, wall.w(), 1.0F), 0.0F, 603979776);
                }

                tilted(g, I18n.get("lyrica.scenes.preview.remix_wall"), wall.x() + 10.0F, wall.y() + 12.0F, 16.0F, -19569, -3.0F);
                Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.scenes.preview.remix_sky"), p.x() + 12.0F, p.y() + p.h() * 0.16F + 1.0F, 15.0F, -1);
                break;
            case MINIMAL:
                Draw.gradient(g, full, r, -14535588, -14009808, false);
                String title = I18n.get("lyrica.scenes.preview.minimal_title");
                String line = I18n.get("lyrica.scenes.preview.minimal_line");
                float tw = Math.max(Draw.width(Fonts.Face.UI, title, 9.5F), Draw.width(Fonts.Face.UI, line, 9.5F));
                Rect card = new Rect(p.x() + 10.0F, p.y() + 10.0F, 33.0F + tw + 8.0F, 35.75F);
                Draw.rounded(g, card, 7.0F, -1946157056);
                Draw.gradient(g, new Rect(card.x() + 8.0F, card.centerY() - 9.0F, 18.0F, 18.0F), 4.0F, -34235, -8692512, true);
                float tx = card.x() + 8.0F + 18.0F + 7.0F;
                Draw.text(g, Fonts.Face.UI, title, tx, card.y() + 6.0F + 1.2F, 9.5F, -1);
                Draw.text(g, Fonts.Face.UI, line, tx, card.y() + 6.0F + 11.9F + 1.2F, 9.5F, Theme.white(0.65F));
        }
    }

    private static void centered(GuiGraphics g, Fonts.Face face, String s, Rect p, float y, float size, int argb) {
        Draw.text(g, face, s, p.centerX() - Draw.width(face, s, size) / 2.0F, y, size, argb);
    }

    private static void tilted(GuiGraphics g, String s, float x, float y, float size, int argb, float degrees) {
        Gui2D.push(g);
        Gui2D.translate(g, x, y + size / 2.0F);
        Gui2D.rotate(g, (float)Math.toRadians(degrees));
        Draw.text(g, Fonts.Face.BOLD, s, 0.0F, -size / 2.0F, size, argb);
        Gui2D.pop(g);
    }

    @Override
    public String tooltip() {
        return this.overDelete ? I18n.get("lyrica.scenes.delete") : null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            if (this.onDelete != null && this.deleteBox().contains(mx, my)) {
                this.onDelete.run();
            } else if (!this.active) {
                this.onClick.run();
            }

            return true;
        } else {
            return false;
        }
    }

    @Environment(EnvType.CLIENT)
    public static final class Save extends Widget {
        private static final int MAX_NAME = 32;
        private final SceneCard.Save.Draft draft;
        private final Consumer<String> save;
        private long caretMovedMs;

        public Save(Rect bounds, SceneCard.Save.Draft draft, Consumer<String> save) {
            super(bounds);
            this.draft = draft;
            this.save = save;
        }

        private boolean naming() {
            return this.draft.get() != null;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            if (!this.naming()) {
                Draw.rounded(g, this.bounds, 16.0F, Theme.white(0.03F * h));
                StudioDraw.dashed(g, this.bounds, 16.0F, 2.0F, Theme.white(0.22F + 0.12F * h));
                String label = I18n.get("lyrica.scenes.save");
                float size = SceneCard.fitSize(Fonts.Face.UI_BOLD, label, 13.0F, 11.0F, this.bounds.w() - 24.0F);
                float top = this.bounds.centerY() - 23.0F;
                float cx = this.bounds.centerX();
                int color = Theme.mix(-3551782, -789256, h);
                Draw.rounded(g, new Rect(cx - 0.9F, top + 4.0F, 1.8F, 14.0F), 0.9F, color);
                Draw.rounded(g, new Rect(cx - 7.0F, top + 10.1F, 14.0F, 1.8F), 0.9F, color);
                Draw.text(
                    g, Fonts.Face.UI_BOLD, label, cx - Draw.width(Fonts.Face.UI_BOLD, label, size) / 2.0F, top + 30.0F + (16.0F - size) / 2.0F, size, color
                );
            } else {
                Draw.rounded(g, this.bounds, 16.0F, -15394521);
                Draw.ring(g, this.bounds, 16.0F, 2.0F, Theme.alpha(-34235, 0.7F));
                float x = this.bounds.x() + 14.0F;
                float w = this.bounds.w() - 28.0F;
                float top = this.bounds.centerY() - 41.0F;
                Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.scenes.name_prompt"), x, top + 1.5F, 13.0F, -789256);
                Rect field = new Rect(x, top + 24.0F, w, 36.0F);
                Draw.rounded(g, field, 10.0F, Theme.white(0.06F));
                Draw.ring(g, field, 10.0F, 1.0F, Theme.alpha(-34235, 0.7F));
                String name = this.draft.get();
                Fonts.Face face = StudioDraw.faceFor(Fonts.Face.UI, name);
                float textW = Draw.width(face, name, 13.0F);
                float room = field.w() - 24.0F;
                float shift = Math.max(0.0F, textW - room);
                Gui2D.scissor(g, (int)(field.x() + 12.0F), (int)field.y(), (int)(field.right() - 10.0F), (int)field.bottom());
                Draw.text(g, face, name, field.x() + 12.0F - shift, field.centerY() - 6.5F, 13.0F, -789256);
                g.disableScissor();
                if ((nowMs - this.caretMovedMs) / 530L % 2L == 0L) {
                    Draw.rounded(g, new Rect(field.x() + 12.0F + textW - shift + 1.0F, field.centerY() - 8.0F, 1.5F, 16.0F), 0.75F, -19569);
                }

                String hint = I18n.get("lyrica.scenes.name_hint");
                Draw.text(g, Fonts.Face.UI, hint, x, field.bottom() + 8.0F + 1.0F, 11.0F, -5656899);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                if (!this.naming()) {
                    this.draft.set("");
                    this.caretMovedMs = Util.getMillis();
                }

                return true;
            } else {
                return false;
            }
        }

        @Override
        public void setFocused(boolean focused) {
            super.setFocused(focused);
            if (!focused && this.naming()) {
                this.draft.set(null);
            }
        }

        @Override
        public boolean charTyped(int codepoint, int modifiers) {
            if (this.naming() && !Character.isISOControl(codepoint)) {
                String name = this.draft.get();
                if (name.length() < 32) {
                    this.draft.set(name + new String(Character.toChars(codepoint)));
                    this.caretMovedMs = Util.getMillis();
                }

                return true;
            } else {
                return false;
            }
        }

        @Override
        public boolean keyPressed(int key, int scancode, int modifiers) {
            if (!this.naming()) {
                return false;
            }

            String name = this.draft.get();
            switch (key) {
                case InputConstants.KEY_ESCAPE:
                    this.draft.set(null);
                    break;
                case InputConstants.KEY_RETURN:
                case InputConstants.KEY_NUMPADENTER:
                    if (!name.isBlank()) {
                        this.draft.set(null);
                        this.save.accept(name.strip());
                    }
                    break;
                case InputConstants.KEY_BACKSPACE:
                    if (!name.isEmpty()) {
                        this.draft.set(name.substring(0, name.offsetByCodePoints(name.length(), -1)));
                        this.caretMovedMs = Util.getMillis();
                    }
                    break;
                default:
                    return false;
            }

            return true;
        }

        @Environment(EnvType.CLIENT)
        public interface Draft {
            String get();

            void set(String value);
        }
    }
}
