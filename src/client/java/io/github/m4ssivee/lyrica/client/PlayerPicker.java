package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.PlayerNames;
import io.github.m4ssivee.lyrica.core.PlayerSession;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class PlayerPicker extends Widget {
    private static final float H = 44.0F;
    private static final float GAP = 8.0F;
    private static final float NAME = 13.0F;
    private static final float SUB = 11.5F;
    private final String label;
    private final String autoName;
    private final String autoSub;
    private final String nowPlaying;
    private final String paused;
    private final String notOpen;
    private final String noTitle;
    private final float labelW;
    private final float maxSub;
    private final boolean oneRow;
    private float scroll;
    private float contentW;
    private List<PlayerPicker.Chip> chips = List.of();
    private int builtVersion = -1;
    private String builtSource = "";
    private long builtAt = Long.MIN_VALUE;

    public PlayerPicker(Rect bounds, String label, float maxSub) {
        this(bounds, label, maxSub, false);
    }

    public PlayerPicker(Rect bounds, String label, float maxSub, boolean oneRow) {
        super(bounds);
        this.oneRow = oneRow;
        this.maxSub = maxSub;
        this.label = label;
        this.labelW = label == null ? 0.0F : Draw.width(Fonts.Face.UI_BOLD, label, 13.0F) + 14.0F;
        this.autoName = I18n.get("lyrica.player.auto");
        this.autoSub = I18n.get("lyrica.player.auto.desc");
        this.nowPlaying = "lyrica.player.now_playing";
        this.paused = "lyrica.player.paused";
        this.notOpen = I18n.get("lyrica.player.not_open");
        this.noTitle = I18n.get("lyrica.player.no_title");
    }

    private static boolean same(String a, String b) {
        return a.toLowerCase(Locale.ROOT).equals(b.toLowerCase(Locale.ROOT));
    }

    private void rebuild(Session s, long nowMs) {
        this.builtVersion = s.playerSessionsVersion();
        this.builtSource = s.playerSource();
        this.builtAt = nowMs;
        List<PlayerPicker.Chip> out = new ArrayList<>();
        float x = this.bounds.x() + this.labelW;
        float y = this.bounds.y();
        List<String[]> items = new ArrayList<>();
        items.add(new String[]{"auto", this.autoName, this.autoSub, "1"});
        boolean sourceSeen = "auto".equals(this.builtSource);

        for (PlayerSession p : s.playerSessions()) {
            if (!items.stream().anyMatch(itx -> same(itx[0], p.app()))) {
                String t = p.title().isEmpty() ? this.noTitle : (p.artist().isEmpty() ? p.title() : p.title() + " · " + p.artist());
                String sub = I18n.get(p.playing() ? this.nowPlaying : this.paused, t);
                items.add(new String[]{p.app(), PlayerNames.friendly(p.app()), sub, p.playing() ? "1" : "0"});
                sourceSeen |= same(p.app(), this.builtSource);
            }
        }

        if (!sourceSeen) {
            items.add(new String[]{this.builtSource, PlayerNames.friendly(this.builtSource), this.notOpen, "0"});
        }

        for (String[] it : items) {
            String sub = this.fit(it[2]);
            Fonts.Face sf = StudioDraw.faceFor(Fonts.Face.UI, sub);
            float w = Math.max(Draw.width(Fonts.Face.UI_BOLD, it[1], 13.0F), Draw.width(sf, sub, 11.5F)) + 28.0F;
            if (!this.oneRow && x + w > this.bounds.right() && x > this.bounds.x() + this.labelW) {
                x = this.bounds.x() + this.labelW;
                y += 52.0F;
            }

            out.add(new PlayerPicker.Chip(new Rect(x, y, w, 44.0F), it[0], it[1], sub, sf, "1".equals(it[3])));
            x += w + 8.0F;
        }

        this.chips = out;
        this.contentW = x - 8.0F - (this.bounds.x() + this.labelW);
        float view = this.bounds.w() - this.labelW;

        for (PlayerPicker.Chip c : out) {
            if (same(c.app(), this.builtSource)) {
                float l = c.r().x() - (this.bounds.x() + this.labelW);
                float r = c.r().right() - (this.bounds.x() + this.labelW);
                if (l < this.scroll) {
                    this.scroll = l;
                }

                if (r > this.scroll + view) {
                    this.scroll = r - view;
                }
            }
        }

        this.scroll = Math.max(0.0F, Math.min(this.scroll, Math.max(0.0F, this.contentW - view)));
    }

    private String fit(String s) {
        Fonts.Face f = StudioDraw.faceFor(Fonts.Face.UI, s);
        if (Draw.width(f, s, 11.5F) <= this.maxSub) {
            return s;
        }

        String cut = s;

        while (cut.length() > 1 && Draw.width(f, cut + "…", 11.5F) > this.maxSub) {
            cut = cut.substring(0, cut.length() - 1);
        }

        return cut.strip() + "…";
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Session s = Session.get();
        boolean listChanged = s.playerSessionsVersion() != this.builtVersion && nowMs - this.builtAt >= 1000L;
        if (this.builtAt == Long.MIN_VALUE || listChanged || !s.playerSource().equals(this.builtSource)) {
            this.rebuild(s, nowMs);
        }

        if (this.label != null) {
            Draw.text(g, Fonts.Face.UI_BOLD, this.label, this.bounds.x(), this.bounds.y() + 22.0F - 7.0F, 13.0F, -5656899);
        }

        float left = this.bounds.x() + this.labelW;
        if (this.oneRow) {
            Gui2D.scissor(g, (int)left, (int)this.bounds.y() - 2, (int)this.bounds.right(), (int)this.bounds.bottom() + 2);
            Gui2D.push(g);
            Gui2D.translate(g, -this.scroll, 0.0F);
        }

        double cmx = this.oneRow ? mx + this.scroll : mx;

        for (PlayerPicker.Chip c : this.chips) {
            boolean on = same(c.app(), this.builtSource);
            boolean over = (!this.oneRow || mx >= left) && c.r().contains(cmx, my);
            Draw.rounded(g, c.r(), 12.0F, on ? Theme.fade(-34235, 0.22F) : Theme.white(over ? 0.1F : 0.05F));
            Draw.ring(g, c.r(), 12.0F, on ? 2.0F : 1.0F, on ? -34235 : Theme.white(0.1F));
            float tx = c.r().x() + 14.0F;
            if (c.playing() && !"auto".equals(c.app())) {
                Draw.rounded(g, new Rect(c.r().x() + 6.0F, c.r().y() + 12.0F, 4.0F, 4.0F), 2.0F, -10757748);
            }

            Draw.text(g, Fonts.Face.UI_BOLD, c.name(), tx, c.r().y() + 7.0F, 13.0F, on ? -789256 : -789256);
            Draw.text(g, c.subFace(), c.sub(), tx, c.r().y() + 25.0F, 11.5F, on ? -19569 : -5656899);
        }

        if (this.oneRow) {
            Gui2D.pop(g);
            g.disableScissor();
            float view = this.bounds.w() - this.labelW;
            if (this.scroll > 0.0F) {
                Draw.gradient(g, new Rect(left, this.bounds.y(), 24.0F, 44.0F), 0.0F, -15328730, 1448486, true);
            }

            if (this.scroll < this.contentW - view - 1.0F) {
                Draw.gradient(g, new Rect(this.bounds.right() - 24.0F, this.bounds.y(), 24.0F, 44.0F), 0.0F, 1448486, -15328730, true);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (this.oneRow && this.bounds.contains(mx, my)) {
            float max = Math.max(0.0F, this.contentW - (this.bounds.w() - this.labelW));
            if (max <= 0.0F) {
                return false;
            }

            this.scroll = (float)Math.max(0.0, Math.min(max, this.scroll - amount * 60.0));
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean contains(double mx, double my) {
        if (this.oneRow) {
            return this.bounds.contains(mx, my);
        }

        for (PlayerPicker.Chip c : this.chips) {
            if (c.r().contains(mx, my)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && (!this.oneRow || !(mx < this.bounds.x() + this.labelW))) {
            double cmx = this.oneRow ? mx + this.scroll : mx;

            for (PlayerPicker.Chip c : this.chips) {
                if (c.r().contains(cmx, my)) {
                    Session.get().setPlayerSource(c.app());
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    @Environment(EnvType.CLIENT)
    private record Chip(Rect r, String app, String name, String sub, Fonts.Face subFace, boolean playing) {
    }
}
