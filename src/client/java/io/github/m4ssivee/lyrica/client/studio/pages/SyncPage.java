package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.PlayerPicker;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class SyncPage implements Page {
    private static final float MATCHES_W = 380.0F;
    private static final float GAP = 20.0F;
    private static final float CHAIN_H = 168.0F;
    private static final float CHAIN_GAP = 14.0F;
    private static final float PICK_H = 44.0F;
    private final String title;
    private final MatchesPanel.Query query = new MatchesPanel.Query();

    public SyncPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "sync";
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

    @Override
    public void opened() {
        Session.get().rescanLrc();
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        Rect body = TextPage.heading(area, this.title, I18n.get("lyrica.sync.desc"), out);
        float leftW = body.w() - 20.0F - 380.0F;
        out.add(new SyncPage.Chain(new Rect(body.x(), body.y(), leftW, 168.0F)));
        out.add(
            new PlayerPicker(new Rect(body.x(), body.y() + 168.0F + 14.0F, leftW, 44.0F), I18n.get("lyrica.player.follow"), 112.0F, true)
                .tooltip(I18n.get("lyrica.player.follow_hint") + " · " + I18n.get("lyrica.player.scroll"))
        );
        float timingY = body.y() + 168.0F + 14.0F + 44.0F + 14.0F;
        out.add(new SyncTiming(new Rect(body.x(), timingY, leftW, body.bottom() - timingY)));
        out.add(new MatchesPanel(new Rect(body.right() - 380.0F, body.y(), 380.0F, body.h()), this.query));
    }

    @Environment(EnvType.CLIENT)
    private static final class Chain extends Widget {
        private static final float PAD_X = 16.0F;
        private static final float PAD_Y = 6.0F;
        private static final float ROW = 52.0F;
        private static final float LABEL_W = 110.0F;
        private static final int GREEN = -10757748;
        private static final int AMBER = -868018;
        private static final int GREY = -9538425;
        private static final int VALUE = -2762526;

        Chain(Rect bounds) {
            super(bounds);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            Draw.rounded(g, this.bounds, 16.0F, -15394521);
            Draw.ring(g, this.bounds, 16.0F, 1.0F, Theme.white(0.07F));
            Session session = Session.get();
            PlaybackView v = session.view();
            boolean live = !v.demo() && v.player() != PlaybackView.PlayerState.NONE;
            String player;
            if (!live) {
                player = I18n.get("lyrica.sync.no_player");
            } else {
                String track = v.artist().isBlank() ? v.title() : I18n.get("lyrica.sync.track", v.title(), v.artist());
                String app = ViewText.appName(session.playerApp());
                player = app.isEmpty() ? track : app + " · " + track;
            }

            this.row(g, 0, live ? -10757748 : -9538425, "lyrica.sync.player", player);
            PlaybackView.LyricsState s = v.lyricsState();

            String lyrics = switch (s) {
                case WORD_TIMED -> "lyrica.sync.word_timed";
                case LINE_TIMED -> "lyrica.sync.line_timed";
                case SEARCHING -> "lyrica.sync.searching";
                case NOT_FOUND -> "lyrica.sync.no_lyrics";
                case INSTRUMENTAL -> "lyrica.sync.instrumental";
            };
            int lyricsDot = !live ? -9538425 : switch (s) {
                case WORD_TIMED, LINE_TIMED -> -10757748;
                case SEARCHING, NOT_FOUND -> -868018;
                case INSTRUMENTAL -> -9538425;
            };
            this.row(g, 1, lyricsDot, "lyrica.sync.lyrics", I18n.get(lyrics));
            boolean words = s == PlaybackView.LyricsState.WORD_TIMED;
            int timingDot = !live ? -9538425 : (words ? -10757748 : (s == PlaybackView.LyricsState.LINE_TIMED ? -868018 : -9538425));
            this.row(g, 2, timingDot, "lyrica.sync.timing", I18n.get(words ? "lyrica.sync.beat" : "lyrica.sync.estimated"));
        }

        private void row(GuiGraphics g, int i, int dot, String labelKey, String value) {
            float top = this.bounds.y() + 6.0F + i * 52.0F;
            float cy = top + 26.0F;
            float x = this.bounds.x() + 16.0F;
            if (i < 2) {
                Draw.rounded(g, new Rect(x, top + 52.0F - 1.0F, this.bounds.w() - 32.0F, 1.0F), 0.0F, Theme.white(0.07F));
            }

            Draw.rounded(g, new Rect(x, cy - 5.0F, 10.0F, 10.0F), 5.0F, dot);
            Draw.text(g, Fonts.Face.UI_BOLD, I18n.get(labelKey), x + 22.0F, cy - 7.0F, 14.0F, -789256);
            float vx = x + 22.0F + 110.0F + 12.0F;
            Fonts.Face face = StudioDraw.faceFor(Fonts.Face.UI, value);
            Draw.text(g, face, StudioDraw.ellipsize(face, value, 14.0F, this.bounds.right() - 16.0F - vx), vx, cy - 7.0F, 14.0F, -2762526);
        }
    }
}
