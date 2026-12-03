package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.client.welcome.WelcomeScreen;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class Rail extends Panel {
    static final List<String> LOOK = List.of("scenes", "text", "surfaces", "motion", "effects");
    static final List<String> SONG = List.of("sync", "clip", "pvp");
    private static final float PAD = 14.0F;
    private static final float ITEM_H = 44.0F;
    private static final float ITEM_GAP = 2.0F;
    private static final int TEXT = -4933176;
    private static final int ACTIVE_TEXT = -12104;
    private static final int READY = -7347280;
    private static final int READY_DOT = -10757748;
    private static final int LOGO_STRONG = -34235;
    private static final int LOGO_SOFT = -19569;
    private static final float SHOW_ROOM = 64.0F;
    private final float lookCaptionY;
    private final float songCaptionY;

    Rail(Rect bounds, List<Page> pages, String selected, Consumer<Page> open) {
        super(bounds, 0.0F, 0, 0);
        float x = bounds.x() + 14.0F;
        float w = bounds.w() - 28.0F - 1.0F;
        this.lookCaptionY = bounds.y() + 58.0F;
        float y = this.lookCaptionY + 19.0F + 2.0F;
        y = this.addItems(pages, LOOK, x, y, w, selected, open);
        this.songCaptionY = y + 8.0F;
        this.addItems(pages, SONG, x, y + 25.0F + 2.0F, w, selected, open);
        Rect card = this.statusCard();
        String show = I18n.get("lyrica.studio.show");
        float sw = Draw.width(Fonts.Face.UI_BOLD, show, 13.0F) + 24.0F;
        String guide = I18n.get("lyrica.studio.setup_guide");
        this.add(new Button(new Rect(x, card.y() - 46.0F, w, 36.0F), guide, Button.Style.QUIET, () -> Mc.setScreen(new WelcomeScreen())));
        this.add(new Rail.ShowButton(new Rect(card.right() - 10.0F - sw, card.y() + 27.0F, sw, 22.0F), show));
    }

    private Rect statusCard() {
        return new Rect(this.bounds.x() + 14.0F, this.bounds.bottom() - 14.0F - 56.0F, this.bounds.w() - 28.0F - 1.0F, 56.0F);
    }

    private float addItems(List<Page> pages, List<String> ids, float x, float y, float w, String selected, Consumer<Page> open) {
        for (String id : ids) {
            Page page = pages.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
            Rail.Item item = this.add(new Rail.Item(new Rect(x, y, w, 44.0F), page, id.equals(selected), open));
            if (!page.available()) {
                item.tooltip(I18n.get("lyrica.studio.soon"));
            }

            y += 46.0F;
        }

        return y;
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Rect b = this.bounds;
        Gui2D.scissor(g, (int)b.x(), (int)b.y(), (int)b.right(), (int)b.bottom());
        Draw.rounded(g, new Rect(b.x(), b.y(), b.w() + 30.0F, b.h()), 23.0F, Theme.white(0.03F));
        g.disableScissor();
        Draw.rounded(g, new Rect(b.right() - 1.0F, b.y(), 1.0F, b.h()), 0.0F, Theme.white(0.07F));
        float lx = b.x() + 14.0F + 10.0F;
        float ly = b.y() + 20.0F;
        Draw.rounded(g, new Rect(lx + 2.0F, ly + 9.0F, 4.0F, 8.0F), 2.0F, -34235);
        Draw.rounded(g, new Rect(lx + 9.0F, ly + 4.0F, 4.0F, 18.0F), 2.0F, -34235);
        Draw.rounded(g, new Rect(lx + 16.0F, ly + 7.0F, 4.0F, 12.0F), 2.0F, -19569);
        Draw.rounded(g, new Rect(lx + 23.0F, ly + 11.0F, 3.0F, 4.0F), 1.5F, -19569);
        Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.studio.name"), lx + 36.0F, ly + 13.0F - 9.5F, 19.0F, -789256);
        caption(g, I18n.get("lyrica.studio.look"), b.x() + 14.0F + 12.0F, this.lookCaptionY);
        caption(g, I18n.get("lyrica.studio.song"), b.x() + 14.0F + 12.0F, this.songCaptionY);
        status(g, this.statusCard());
        super.render(g, mx, my, nowMs);
    }

    private static void caption(GuiGraphics g, String s, float x, float y) {
        for (int i = 0; i < s.length(); i++) {
            String c = s.substring(i, i + 1);
            Draw.text(g, Fonts.Face.UI_BOLD, c, x, y + 1.0F, 11.0F, -7235672);
            x += Draw.width(Fonts.Face.UI_BOLD, c, 11.0F) + 1.2F;
        }
    }

    private static void status(GuiGraphics g, Rect r) {
        Session session = Session.get();
        Draw.rounded(g, r, 12.0F, Theme.white(0.04F));
        float x = r.x() + 12.0F;
        if (!session.lyricsShown()) {
            Draw.rounded(g, new Rect(x, r.y() + 13.25F, 8.0F, 8.0F), 4.0F, -34235);
            Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.studio.status.hidden"), x + 16.0F, r.y() + 11.25F, 12.0F, -19569);
            String detail = I18n.get("lyrica.studio.detail.hidden", Keys.HIDE.getTranslatedKeyMessage().getString());
            Draw.text(g, Fonts.Face.UI, StudioDraw.ellipsize(Fonts.Face.UI, detail, 12.0F, r.w() - 24.0F - 64.0F), x, r.y() + 31.5F, 12.0F, -5656899);
        } else {
            PlaybackView view = session.view();
            ViewText.Status status = ViewText.status(view);
            boolean ready = status == ViewText.Status.READY;
            String key = status.name().toLowerCase(Locale.ROOT);
            Draw.rounded(g, new Rect(x, r.y() + 13.25F, 8.0F, 8.0F), 4.0F, ready ? -10757748 : -34235);
            Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.studio.status." + key), x + 16.0F, r.y() + 11.25F, 12.0F, ready ? -7347280 : -19569);
            String app = ViewText.appName(session.playerApp());
            String detail = I18n.get("lyrica.studio.detail." + key);
            if (!app.isEmpty() && status != ViewText.Status.NO_PLAYER) {
                detail = app + " · " + detail;
            }

            Fonts.Face face = StudioDraw.faceFor(Fonts.Face.UI, detail);
            Draw.text(g, face, StudioDraw.ellipsize(face, detail, 12.0F, r.w() - 24.0F), x, r.y() + 31.5F, 12.0F, -5656899);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Item extends Widget {
        private final Page page;
        private final boolean selected;
        private final Consumer<Page> open;
        private final StudioDraw.Icon icon;

        Item(Rect bounds, Page page, boolean selected, Consumer<Page> open) {
            super(bounds);
            this.page = page;
            this.selected = selected;
            this.open = open;
            this.icon = StudioDraw.Icon.valueOf(page.id().toUpperCase(Locale.ROOT));
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            boolean on = this.page.available();
            if (this.selected) {
                Draw.rounded(g, this.bounds, 12.0F, Theme.alpha(-34235, 0.16F));
            } else if (on) {
                Draw.rounded(g, this.bounds, 12.0F, Theme.white(0.05F * h));
            }

            int color = this.selected ? -12104 : (on ? Theme.mix(-4933176, -789256, h) : Theme.fade(-4933176, 0.45F));
            StudioDraw.icon(g, this.icon, this.bounds.x() + 12.0F, this.bounds.y() + 13.0F, 18.0F, color);
            Draw.text(g, this.selected ? Fonts.Face.UI_BOLD : Fonts.Face.UI, this.page.title(), this.bounds.x() + 42.0F, this.bounds.y() + 15.0F, 14.0F, color);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                if (this.page.available() && !this.selected) {
                    this.open.accept(this.page);
                }

                return true;
            } else {
                return false;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class ShowButton extends Button {
        ShowButton(Rect bounds, String label) {
            super(bounds, label, Button.Style.PRIMARY, () -> {
                if (!Session.get().lyricsShown()) {
                    Session.get().toggleLyricsShown();
                }
            });
        }

        @Override
        public boolean contains(double mx, double my) {
            return !Session.get().lyricsShown() && super.contains(mx, my);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            if (!Session.get().lyricsShown()) {
                super.render(g, mx, my, nowMs);
            }
        }
    }
}
