package io.github.m4ssivee.lyrica.client.studio;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.LrcLibClient;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class MatchRow extends Widget {
    private static final float RADIUS = 12.0F;
    private static final float BORDER = 2.0F;
    private static final float PAD = 12.0F;
    private static final int SOFT = -2762526;
    private static final int DIM = -4933176;
    private static final int SELECTED_FILL = -14213855;
    private final Supplier<LrcLibClient.Candidate> candidate;
    private final Anim chosen = new Anim(0.0F);
    private String detail = "";
    private String detailKey = "";

    public MatchRow(Rect bounds, Supplier<LrcLibClient.Candidate> candidate) {
        super(bounds);
        this.candidate = candidate;
    }

    @Override
    public boolean contains(double mx, double my) {
        return this.candidate.get() != null && super.contains(mx, my);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        LrcLibClient.Candidate c = this.candidate.get();
        if (c != null) {
            Session session = Session.get();
            PlaybackView v = session.view();
            boolean inUse = session.chosenId() == c.id();
            float h = this.hoverAmount(mx, my, nowMs);
            this.chosen.target(inUse ? 1.0F : 0.0F);
            float sel = this.chosen.get(nowMs);
            if (!c.synced()) {
                h = 0.0F;
            }

            float dim = c.synced() ? 1.0F : 0.5F;
            Draw.rounded(g, this.bounds, 12.0F, Theme.mix(Theme.white(0.04F * h), -14213855, sel));
            Draw.ring(g, this.bounds, 12.0F, 2.0F, Theme.mix(Theme.white(0.08F + 0.1F * h), -34235, sel));
            float x = this.bounds.x() + 12.0F;
            float w = this.bounds.w() - 24.0F;
            float pillW = 0.0F;
            if (inUse) {
                String label = I18n.get("lyrica.sync.in_use");
                pillW = Draw.width(Fonts.Face.UI_BOLD, label, 11.0F) + 14.0F;
                Rect pill = new Rect(this.bounds.right() - 12.0F - pillW, this.bounds.y() + 12.0F, pillW, 20.0F);
                Draw.rounded(g, pill, 10.0F, -34235);
                Draw.text(g, Fonts.Face.UI_BOLD, label, pill.x() + 7.0F, pill.centerY() - 5.5F, 11.0F, -15069946);
                pillW += 8.0F;
            }

            Fonts.Face tf = StudioDraw.faceFor(Fonts.Face.UI_BOLD, c.title());
            Draw.text(g, tf, StudioDraw.ellipsize(tf, c.title(), 14.0F, w - pillW), x, this.bounds.y() + 12.0F + 1.5F, 14.0F, Theme.fade(-789256, dim));
            String d = this.detail(c, v.durationMs(), inUse && v.lyricsState() == PlaybackView.LyricsState.WORD_TIMED);
            Fonts.Face df = StudioDraw.faceFor(Fonts.Face.UI, d);
            Draw.text(
                g,
                df,
                StudioDraw.ellipsize(df, d, 12.5F, w),
                x,
                this.bounds.y() + 12.0F + 17.0F + 5.0F + 1.0F,
                12.5F,
                Theme.fade(Theme.mix(-4933176, -2762526, sel), dim)
            );
        }
    }

    private String detail(LrcLibClient.Candidate c, long trackMs, boolean wordTimed) {
        String key = c.id() + "|" + trackMs / 1000L + "|" + wordTimed;
        if (!key.equals(this.detailKey)) {
            this.detailKey = key;
            String timing = I18n.get(!c.synced() ? "lyrica.sync.plain" : (wordTimed ? "lyrica.sync.word" : "lyrica.sync.line"));
            StringBuilder b = new StringBuilder();
            if (!c.artist().isBlank()) {
                b.append(c.artist()).append(" · ");
            }

            b.append(timing);
            String length = length(c.durationMs(), trackMs);
            if (c.synced() && !length.isEmpty()) {
                b.append(" · ").append(length);
            }

            this.detail = b.toString();
        }

        return this.detail;
    }

    static String length(long matchMs, long trackMs) {
        if (matchMs > 0L && trackMs > 0L) {
            long s = Math.round((matchMs - trackMs) / 1000.0);
            return s == 0L ? I18n.get("lyrica.sync.same") : I18n.get(s > 0L ? "lyrica.sync.longer" : "lyrica.sync.shorter", Math.abs(s));
        } else {
            return "";
        }
    }

    @Override
    public String tooltip() {
        LrcLibClient.Candidate c = this.candidate.get();
        return c != null && !c.synced() ? I18n.get("lyrica.sync.unusable") : null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        LrcLibClient.Candidate c = this.candidate.get();
        if (button == InputConstants.MOUSE_BUTTON_LEFT && c != null && c.synced() && this.contains(mx, my)) {
            Session.get().useCandidate(c.id());
            return true;
        } else {
            return false;
        }
    }
}
