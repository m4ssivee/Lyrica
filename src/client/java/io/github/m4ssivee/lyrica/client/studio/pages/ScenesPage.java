package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.studio.SceneCard;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Scene;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class ScenesPage implements Page {
    private static final float QUICK_W = 292.0F;
    private static final float GAP = 20.0F;
    private static final float HEADER_H = 36.0F;
    private static final float COLUMNS = 3.0F;
    private static final float CARD_GAP = 12.0F;
    private static final int ROWS = 2;
    private static final int PER_PAGE = 6;
    private final StudioScreen.Nav nav;
    private final String title;
    private boolean mine;
    private boolean opened;
    private int cardPage;
    private String draft;

    public ScenesPage(StudioScreen.Nav nav, String title) {
        this.nav = nav;
        this.title = title;
    }

    @Override
    public String id() {
        return "scenes";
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
    public void build(Rect area, List<Widget> out) {
        Session session = Session.get();
        Scene active = session.scenes().active();
        if (!this.opened) {
            this.opened = true;
            this.mine = !active.builtIn();
            this.cardPage = -1;
        }

        float leftW = area.w() - 20.0F - 292.0F;
        Rect left = new Rect(area.x(), area.y(), leftW, area.h());
        out.add(new Label(new Rect(left.x(), left.y(), 200.0F, 36.0F), I18n.get("lyrica.scenes.title"), Fonts.Face.BOLD, 17.0F, -789256));
        String builtIn = I18n.get("lyrica.scenes.built_in");
        String myScenes = I18n.get("lyrica.scenes.my_scenes");
        float cell = Math.max(Draw.width(Fonts.Face.UI_BOLD, builtIn, 12.0F), Draw.width(Fonts.Face.UI_BOLD, myScenes, 12.0F)) + 24.0F;
        float switchW = 2.0F * cell + 4.0F + 6.0F;
        out.add(
            new Segmented<>(
                new Rect(left.right() - switchW, left.y(), switchW, 36.0F), List.of(false, true), m -> m ? myScenes : builtIn, () -> this.mine, m -> {
                    if (m != this.mine) {
                        this.mine = m;
                        this.draft = null;
                        this.cardPage = -1;
                        this.nav.rebuild();
                    }
                }
            )
        );
        float gridY = left.y() + 36.0F + 10.0F;
        Rect grid = new Rect(left.x(), gridY, leftW, left.bottom() - gridY);
        List<Scene> shown = new ArrayList<>();

        for (Scene s : session.scenes().all()) {
            if (s.builtIn() != this.mine) {
                shown.add(s);
            }
        }

        int count = shown.size() + 1;
        int pages = Math.max(1, (count + 6 - 1) / 6);
        if (this.cardPage < 0) {
            int at = 0;

            for (int i = 0; i < shown.size(); i++) {
                if (shown.get(i).id().equals(active.id())) {
                    at = i;
                }
            }

            this.cardPage = at / 6;
        }

        this.cardPage = Math.clamp(this.cardPage, 0, pages - 1);
        if (pages > 1) {
            List<Integer> numbers = new ArrayList<>();

            for (int n = 0; n < pages; n++) {
                numbers.add(n);
            }

            float pw = pages * 34 + 4 + 6;
            out.add(
                new Segmented<>(
                    new Rect(left.right() - switchW - 10.0F - pw, left.y(), pw, 36.0F), numbers, n -> String.valueOf(n + 1), () -> this.cardPage, n -> {
                        if (n != this.cardPage) {
                            this.cardPage = n;
                            this.draft = null;
                            this.nav.rebuild();
                        }
                    }
                )
            );
        }

        int first = this.cardPage * 6;
        int rows = 2;
        Rect[] rowRects = grid.rows(rows, 12.0F);

        for (int i = first; i < Math.min(count, first + 6); i++) {
            int slot = i - first;
            Rect c = rowRects[slot / 3].columns(3, 12.0F)[slot % 3];
            if (i < shown.size()) {
                Scene s = shown.get(i);
                out.add(new SceneCard(c, s, s.id().equals(active.id()), () -> {
                    session.activateScene(s.id());
                    this.nav.rebuild();
                }, s.builtIn() ? null : () -> {
                    session.deleteScene(s.id());
                    this.nav.rebuild();
                }));
            } else {
                out.add(new SceneCard.Save(c, new SceneCard.Save.Draft() {
                    @Override
                    public String get() {
                        return ScenesPage.this.draft;
                    }

                    @Override
                    public void set(String name) {
                        ScenesPage.this.draft = name;
                    }
                }, name -> {
                    session.saveSceneAs(name);
                    this.mine = true;
                    this.cardPage = -1;
                    this.nav.rebuild();
                }));
            }
        }

        if (this.mine && shown.isEmpty()) {
            Rect rest = rowRects[0].columns(3, 12.0F)[1];
            Rect help = new Rect(rest.x() + 4.0F, rest.y(), grid.right() - rest.x() - 4.0F, rest.h());
            out.add(new Label(help, I18n.get("lyrica.scenes.empty"), Fonts.Face.UI, 13.0F, -5656899));
        }

        out.add(new QuickTune(new Rect(left.right() + 20.0F, area.y(), 292.0F, area.h()), active.name(), this.nav));
    }
}
