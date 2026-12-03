package io.github.m4ssivee.lyrica.client.studio;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class FontCard extends Widget {
    private static final float RADIUS = 14.0F;
    private static final float BORDER = 2.0F;
    private static final float PAD_X = 14.0F;
    private static final float PAD_Y = 12.0F;
    private static final float TEXT = 12.5F;
    private static final float LINE = 16.25F;
    private static final int FILL = -15394521;
    private static final int HOVER_FILL = -14933710;
    private static final int SELECTED_FILL = -14213855;
    private final Fonts.Face face;
    private final float sampleSize;
    private final String name;
    private final String description;
    private final BooleanSupplier selected;
    private final Runnable onClick;
    private final Runnable openFolder;
    private final Anim chosen;
    private final Anim folderHover = new Anim(0.0F);
    private boolean overFolder;

    public FontCard(
        Rect bounds, Fonts.Face face, float sampleSize, String name, String description, BooleanSupplier selected, Runnable onClick, Runnable openFolder
    ) {
        super(bounds);
        this.face = face;
        this.sampleSize = sampleSize;
        this.name = name;
        this.description = description;
        this.selected = selected;
        this.onClick = onClick;
        this.openFolder = openFolder;
        this.chosen = new Anim(selected.getAsBoolean() ? 1.0F : 0.0F);
    }

    private Rect folderBox() {
        return new Rect(this.bounds.right() - 8.0F - 28.0F, this.bounds.y() + 8.0F, 28.0F, 28.0F);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        this.chosen.target(this.selected.getAsBoolean() ? 1.0F : 0.0F);
        float sel = this.chosen.get(nowMs);
        int base = Theme.mix(-15394521, -14933710, h);
        Draw.rounded(g, this.bounds, 14.0F, Theme.mix(base, -14213855, sel));
        Draw.ring(g, this.bounds, 14.0F, 2.0F, Theme.mix(Theme.white(0.08F + 0.08F * h), -34235, sel));
        float textW = this.bounds.w() - 28.0F;
        String sample = I18n.get("lyrica.text.sample");
        float size = SceneCard.fitSize(this.face, sample, this.sampleSize, this.sampleSize * 0.6F, textW - (this.openFolder != null ? 30 : 0));
        Draw.text(g, this.face, sample, this.bounds.x() + 14.0F, this.bounds.y() + 12.0F + 2.0F, size, -789256);
        float descY = this.bounds.bottom() - 12.0F - 16.25F;
        Fonts.Face nameFace = StudioDraw.faceFor(Fonts.Face.UI_BOLD, this.name);
        Draw.text(g, nameFace, StudioDraw.ellipsize(nameFace, this.name, 12.5F, textW), this.bounds.x() + 14.0F, descY - 2.0F - 16.25F + 1.875F, 12.5F, -789256);
        Fonts.Face descFace = StudioDraw.faceFor(Fonts.Face.UI_BOLD, this.description);
        Draw.text(
            g,
            descFace,
            StudioDraw.ellipsize(descFace, this.description, 12.5F, textW),
            this.bounds.x() + 14.0F,
            descY + 1.875F,
            12.5F,
            Theme.mix(-5656899, -19569, sel)
        );
        if (this.openFolder != null) {
            Rect f = this.folderBox();
            this.overFolder = f.contains(mx, my);
            this.folderHover.target(this.overFolder ? 1.0F : 0.0F);
            float fh = this.folderHover.get(nowMs);
            Draw.rounded(g, f, 8.0F, Theme.white(0.06F + 0.08F * fh));
            folderIcon(g, f.centerX(), f.centerY(), Theme.mix(-3551782, -789256, fh));
        }
    }

    static void folderIcon(GuiGraphics g, float cx, float cy, int color) {
        Draw.rounded(g, new Rect(cx - 7.0F, cy - 5.5F, 6.0F, 3.0F), 1.0F, color);
        Draw.ring(g, new Rect(cx - 7.0F, cy - 3.5F, 14.0F, 9.5F), 1.5F, 1.6F, color);
    }

    @Override
    public String tooltip() {
        return this.overFolder ? I18n.get("lyrica.text.font.folder_tip") : super.tooltip();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            if (this.openFolder != null && this.folderBox().contains(mx, my)) {
                this.openFolder.run();
            } else {
                this.onClick.run();
            }

            return true;
        } else {
            return false;
        }
    }

    @Environment(EnvType.CLIENT)
    public static final class Add extends Widget {
        private final Runnable openFolder;

        public Add(Rect bounds, Runnable openFolder) {
            super(bounds);
            this.openFolder = openFolder;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            Draw.rounded(g, this.bounds, 14.0F, Theme.white(0.03F * h));
            StudioDraw.dashed(g, this.bounds, 14.0F, 2.0F, Theme.white(0.22F + 0.12F * h));
            String label = I18n.get("lyrica.text.font.add");
            float cx = this.bounds.centerX();
            float top = this.bounds.centerY() - 21.0F;
            int color = Theme.mix(-3551782, -789256, h);
            Draw.rounded(g, new Rect(cx - 0.9F, top + 3.0F, 1.8F, 14.0F), 0.9F, color);
            Draw.rounded(g, new Rect(cx - 7.0F, top + 9.1F, 14.0F, 1.8F), 0.9F, color);
            Draw.text(g, Fonts.Face.UI_BOLD, label, cx - Draw.width(Fonts.Face.UI_BOLD, label, 13.0F) / 2.0F, top + 26.0F + 1.5F, 13.0F, color);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                this.openFolder.run();
                return true;
            } else {
                return false;
            }
        }
    }
}
