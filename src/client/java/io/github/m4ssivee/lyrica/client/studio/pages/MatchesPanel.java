package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.MatchRow;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.TextField;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.LrcLibClient;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class MatchesPanel extends Panel {
    private static final float PAD = 16.0F;
    private static final float GAP = 10.0F;
    private static final float FIELD_H = 44.0F;
    private static final float ROW_H = 65.0F;
    private static final float BUTTON_H = 44.0F;
    private static final int ROWS = 4;
    private final MatchesPanel.Query query;
    private final float listY;

    MatchesPanel(Rect bounds, MatchesPanel.Query query) {
        super(bounds, 16.0F, -15394521, Theme.white(0.07F));
        this.query = query;
        float x = bounds.x() + 16.0F;
        float w = bounds.w() - 32.0F;
        float y = bounds.y() + 16.0F + 18.0F + 10.0F;
        this.add(new TextField(new Rect(x, y, w, 44.0F), I18n.get("lyrica.sync.search_hint"), () -> query.text, t -> query.text = t) {
            @Override
            public boolean keyPressed(int key, int scancode, int modifiers) {
                if (this.focused && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && !MatchesPanel.demo()) {
                    Session.get().findMatches(query.text);
                }

                return super.keyPressed(key, scancode, modifiers);
            }

            @Override
            public boolean mouseClicked(double mx, double my, int button) {
                return !MatchesPanel.demo() && super.mouseClicked(mx, my, button);
            }
        });
        this.listY = y + 44.0F + 10.0F;

        for (int i = 0; i < 4; i++) {
            int index = i;
            this.add(new MatchRow(new Rect(x, this.listY + i * 75.0F, w, 65.0F), () -> row(index)));
        }

        Session session = Session.get();
        String reload = I18n.get("lyrica.sync.reload");
        float rw = Draw.width(Fonts.Face.UI_BOLD, reload, 13.0F) + 32.0F;
        float by = bounds.bottom() - 16.0F - 44.0F;
        this.add(new Button(new Rect(x, by, w - rw - 8.0F, 44.0F), I18n.get("lyrica.sync.load_lrc"), session::openLrcFolder))
            .tooltip(I18n.get("lyrica.sync.load_tip"));
        this.add(new Button(new Rect(x + w - rw, by, rw, 44.0F), reload, Button.Style.QUIET, session::rescanLrc)).tooltip(I18n.get("lyrica.sync.reload_tip"));
        this.refresh();
    }

    private static boolean demo() {
        return Session.get().view().demo();
    }

    private static LrcLibClient.Candidate row(int i) {
        Session.Matches m = Session.get().matches();
        return !demo() && m != null && !m.loading() && i < m.items().size() ? m.items().get(i) : null;
    }

    private void refresh() {
        Session session = Session.get();
        PlaybackView v = session.view();
        if (!v.demo()) {
            String track = v.title() + "\n" + v.artist();
            if (!track.equals(this.query.track) || session.matches() == null) {
                if (!track.equals(this.query.track)) {
                    this.query.track = track;
                    this.query.text = (v.title() + " " + v.artist()).strip();
                }

                session.findMatches(this.query.text);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        this.refresh();
        boolean demo = demo();
        super.render(g, mx, my, nowMs);
        float x = this.bounds.x() + 16.0F;
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.sync.matches"), x, this.bounds.y() + 16.0F + 1.5F, 15.0F, -789256);
        Session.Matches m = Session.get().matches();
        String note = demo
            ? I18n.get("lyrica.sync.demo")
            : (m != null && !m.loading() ? (m.items().isEmpty() ? I18n.get("lyrica.sync.none") : null) : I18n.get("lyrica.sync.looking"));
        if (demo) {
            Draw.rounded(g, this.bounds.inset(1.0F), 15.0F, Theme.alpha(-15394521, 0.6F));
        }

        if (note != null) {
            Draw.text(g, Fonts.Face.UI, note, x, this.listY + 12.0F, 13.0F, demo ? -3551782 : -5656899);
        }
    }

    @Environment(EnvType.CLIENT)
    static final class Query {
        String text = "";
        String track = "";
    }
}
