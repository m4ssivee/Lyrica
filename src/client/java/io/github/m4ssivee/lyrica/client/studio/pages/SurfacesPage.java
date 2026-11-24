package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Scene;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class SurfacesPage implements Page {
    private static final float CONTROLS_W = 320.0F;
    private static final float GAP = 20.0F;
    private static final float TILES_H = 62.0F;
    private static final float TILES_GAP = 12.0F;
    private final StudioScreen.Nav nav;
    private final String title;

    public SurfacesPage(StudioScreen.Nav nav, String title) {
        this.nav = nav;
        this.title = title;
    }

    @Override
    public String id() {
        return "surfaces";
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
    public void build(Rect area, List<Widget> out) {
        Rect body = TextPage.heading(area, this.title, I18n.get("lyrica.surfaces.desc"), out);
        String show = I18n.get("lyrica.surfaces.showScan");
        float showW = Draw.width(Fonts.Face.UI_BOLD, show, 13.0F) + 12.0F + 40.0F;
        out.add(
            new Toggle(
                    new Rect(area.right() - showW, area.y() + 2.0F, showW, 44.0F),
                    show,
                    () -> Session.get().look().showScan,
                    v -> TextControls.edit(Session.get().look().showScan != v, l -> l.showScan = v)
                )
                .disabledWhen(DisabledReasons.NOT_GRAFFITI)
        );
        float leftW = body.w() - 20.0F - 320.0F;
        SurfacesScan scan = new SurfacesScan();
        Rect map = new Rect(body.x(), body.y(), leftW, body.h() - 12.0F - 62.0F);
        out.add(scan.map(map).disabledWhen(DisabledReasons.NOT_GRAFFITI));
        Rect[] tiles = new Rect(body.x(), map.bottom() + 12.0F, leftW, 62.0F).columns(3, 10.0F);

        for (int i = 0; i < 3; i++) {
            out.add(scan.tile(tiles[i], i).disabledWhen(DisabledReasons.NOT_GRAFFITI));
        }

        out.add(new SurfacesControls(new Rect(body.right() - 320.0F, body.y(), 320.0F, body.h())));
        if (!Session.get().sceneKind().writesOnBlocks()) {
            String reason = I18n.get("lyrica.disabled.graffiti_only");
            out.add(new Label(new Rect(map.x(), map.centerY() - 34.0F, map.w(), 18.0F), () -> reason, Fonts.Face.UI_BOLD, 14.0F, -789256, Label.Align.CENTER));
            String sw = I18n.get("lyrica.surfaces.switch");
            float bw = Draw.width(Fonts.Face.UI_BOLD, sw, 13.0F) + 40.0F;
            out.add(new Button(new Rect(map.centerX() - bw / 2.0F, map.centerY() - 4.0F, bw, 44.0F), sw, Button.Style.PRIMARY, this::switchToGraffiti));
        }
    }

    private void switchToGraffiti() {
        Session session = Session.get();

        for (Scene s : session.scenes().all()) {
            if (s.kind() == SceneKind.GRAFFITI) {
                session.activateScene(s.id());
                break;
            }
        }

        this.nav.rebuild();
    }
}
