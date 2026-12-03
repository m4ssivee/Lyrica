package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.Pose;
import io.github.m4ssivee.lyrica.core.motion.WordFill;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class MotionCards {
    static final long LOOP_MS = 1600L;
    private static final long ENTER_MS = 700L;
    private static final long EXIT_FROM_MS = 450L;
    private static final long EXIT_MS = 750L;
    private static final long FILL_MS = 1000L;
    private static final int HOVER_FILL = -14933710;
    private static final int PREVIEW_FILL = -14999501;

    private MotionCards() {
    }

    @Environment(EnvType.CLIENT)
    private abstract static class Base extends Widget {
        private final BooleanSupplier selected;
        private final Runnable choose;
        private boolean playing;
        private long startMs;
        final String sample;
        final float sampleW;
        final float size;
        private final String[] typed;
        private final float[] typedW;

        Base(Rect bounds, String sample, float size, BooleanSupplier selected, Runnable choose) {
            super(bounds);
            this.sample = sample;
            this.size = size;
            this.sampleW = Draw.width(Fonts.Face.BOLD, sample, size);
            this.selected = selected;
            this.choose = choose;
            this.typed = new String[sample.length() + 1];
            this.typedW = new float[sample.length() + 1];

            for (int i = 0; i <= sample.length(); i++) {
                this.typed[i] = sample.substring(0, i);
                this.typedW[i] = Draw.width(Fonts.Face.BOLD, this.typed[i], size);
            }
        }

        boolean selected() {
            return this.selected.getAsBoolean();
        }

        long phase(float hover, long nowMs, long[] loop) {
            boolean play = this.enabled() && (hover > 0.5F || this.selected());
            if (play && !this.playing) {
                this.startMs = nowMs;
            }

            this.playing = play;
            if (!play) {
                return -1L;
            }

            long since = Math.max(0L, nowMs - this.startMs);
            loop[0] = since / 1600L;
            return since % 1600L;
        }

        void drawPose(GuiGraphics g, Pose p, float cx, float cy, int argb) {
            float cap = this.size * 0.73F;
            float alpha = Math.max(0.0F, Math.min(1.0F, p.alpha()));
            if (!(alpha <= 0.01F)) {
                int n = this.sample.length();
                int shown = p.reveal() >= 1.0F ? n : Math.max(0, Math.min(n, (int)Math.ceil(p.reveal() * n - 0.001F)));
                Gui2D.push(g);
                Gui2D.translate(g, cx + p.dx() * cap, cy + p.dy() * cap);
                if (p.tiltDeg() != 0.0F) {
                    Gui2D.rotate(g, (float)Math.toRadians(p.tiltDeg()));
                }

                Gui2D.scale(g, Math.max(0.02F, p.scaleX()), Math.max(0.02F, p.scaleY()));
                int color = Theme.fade(argb, alpha);
                Draw.text(g, Fonts.Face.BOLD, this.typed[shown], -this.sampleW / 2.0F, -this.size / 2.0F, this.size, color);
                if (shown < n) {
                    Draw.fill(g, -this.sampleW / 2.0F + this.typedW[shown] + 1.5F, -cap * 0.75F, 2.0F, cap * 1.5F, -34235);
                }

                Gui2D.pop(g);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                this.choose.run();
                return true;
            } else {
                return false;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    static final class EntranceCard extends MotionCards.Base {
        private static final float RADIUS = 14.0F;
        private static final float BORDER = 2.0F;
        private static final float CAPTION_H = 44.0F;
        private final Entrance entrance;
        private final String name;
        private final String description;
        private final long[] loop = new long[1];

        EntranceCard(Rect bounds, Entrance entrance, String name, String description, String sample, BooleanSupplier selected, Runnable choose) {
            super(bounds, sample, 24.0F, selected, choose);
            this.entrance = entrance;
            this.name = name;
            this.description = description;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            boolean sel = this.selected();
            int base = Theme.mix(-15394521, -14933710, h);
            Draw.rounded(g, this.bounds, 14.0F, sel ? Theme.mix(base, -34235, 0.1F) : base);
            Rect p = new Rect(this.bounds.x() + 2.0F, this.bounds.y() + 2.0F, this.bounds.w() - 4.0F, this.bounds.h() - 4.0F - 44.0F);
            Gui2D.scissor(g, (int)Math.ceil(p.x()), (int)Math.ceil(p.y()), (int)Math.floor(p.right()), (int)Math.floor(p.bottom()));
            Draw.rounded(g, new Rect(p.x(), p.y(), p.w(), p.h() + 14.0F), 12.0F, -14999501);
            long phase = this.phase(h, nowMs, this.loop);
            Pose pose = phase >= 0L && phase < 700L ? LineMotion.entrance(this.entrance, (float)phase / 700.0F, 0, 1, (int)this.loop[0]) : Pose.REST;
            this.drawPose(g, pose, p.centerX(), p.centerY(), -789256);
            g.disableScissor();
            Draw.ring(g, this.bounds, 14.0F, 2.0F, sel ? -34235 : Theme.white(0.08F + 0.1F * h));
            float x = this.bounds.x() + 12.0F;
            Draw.text(g, Fonts.Face.UI_BOLD, this.name, x, p.bottom() + 7.0F, 13.5F, -789256);
            Draw.text(g, Fonts.Face.UI, this.description, x, p.bottom() + 24.0F, 11.5F, sel ? -3551782 : -5656899);
        }
    }

    @Environment(EnvType.CLIENT)
    static final class Tile extends MotionCards.Base {
        private static final float RADIUS = 10.0F;
        private final WordFill fill;
        private final Exit exit;
        private final String name;
        private final float nameW;
        private final long[] loop = new long[1];
        private final String hint;

        Tile(Rect bounds, WordFill fill, Exit exit, String name, String sample, BooleanSupplier selected, Runnable choose) {
            super(bounds, sample, 15.0F, selected, choose);
            this.fill = fill;
            this.exit = exit;
            this.name = name;
            this.nameW = Draw.width(Fonts.Face.UI_BOLD, name, 12.5F);
            this.hint = fill != WordFill.MIX && exit != Exit.MIX ? null : I18n.get("lyrica.motion.mix_sub");
        }

        @Override
        public String tooltip() {
            return this.hint;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            float sel = this.selected() ? 1.0F : 0.0F;
            Draw.rounded(g, this.bounds, 10.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.12F), sel));
            Draw.ring(g, this.bounds, 10.0F, 2.0F, Theme.mix(Theme.white(0.1F + 0.1F * h), -34235, sel));
            float cx = this.bounds.centerX();
            float cy = this.bounds.y() + 22.0F;
            long phase = this.phase(h, nowMs, this.loop);
            if (this.fill != null) {
                this.drawFill(g, phase, cx, cy);
            } else {
                Pose pose = phase < 450L ? Pose.REST : LineMotion.exit(this.exit, (float)(phase - 450L) / 750.0F, 0, 1, (int)this.loop[0]);
                this.drawPose(g, pose, cx, cy, -789256);
            }

            int text = Theme.mix(-3551782, -789256, Math.max(sel, h * 0.6F));
            Draw.text(g, Fonts.Face.UI_BOLD, this.name, cx - this.nameW / 2.0F, this.bounds.bottom() - 23.0F, 12.5F, text);
        }

        private void drawFill(GuiGraphics g, long phase, float cx, float cy) {
            float amount = phase < 0L ? 1.0F : Math.min(1.0F, (float)phase / 1000.0F);
            WordFill kind = LineMotion.pick(this.fill, (int)this.loop[0]);
            Pose pose = LineMotion.fill(kind, amount, phase < 0L ? 10000.0F : (float)phase);
            int dim = Theme.white(0.35F);
            switch (kind) {
                case SWEEP:
                    this.drawPose(g, Pose.REST, cx, cy, dim);
                    if (pose.reveal() <= 0.0F) {
                        return;
                    }

                    float x = cx - this.sampleW / 2.0F;
                    Gui2D.scissor(g, (int)Math.floor(x - 2.0F), (int)(cy - this.size), (int)Math.ceil(x + this.sampleW * pose.reveal()), (int)(cy + this.size));
                    this.drawPose(g, Pose.REST, cx, cy, -19569);
                    g.disableScissor();
                    break;
                case BOUNCE:
                    this.drawPose(g, pose, cx, cy, phase < 0L ? -789256 : -19569);
                    break;
                default:
                    float glow = phase < 0L ? 0.0F : amount;
                    if (glow > 0.02F) {
                        int halo = Theme.alpha(-34235, 0.35F * glow);
                        this.drawPose(g, pose, cx - 1.2F, cy, halo);
                        this.drawPose(g, pose, cx + 1.2F, cy, halo);
                        this.drawPose(g, pose, cx, cy - 1.2F, halo);
                        this.drawPose(g, pose, cx, cy + 1.2F, halo);
                    }

                    this.drawPose(g, pose, cx, cy, phase < 0L ? -789256 : Theme.mix(dim, -19569, glow));
            }
        }
    }
}
