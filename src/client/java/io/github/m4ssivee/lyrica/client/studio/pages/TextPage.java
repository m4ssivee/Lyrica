package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.ColorPopover;
import io.github.m4ssivee.lyrica.client.studio.FontCard;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.FontChoice;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class TextPage implements Page {
    private static final float CONTROLS_W = 320.0F;
    private static final float GAP = 20.0F;
    private static final float PREVIEW_H = 176.0F;
    private static final List<FontChoice> FACES = List.of(FontChoice.MINECRAFT, FontChoice.BOLD, FontChoice.ROUNDED, FontChoice.POSTER, FontChoice.HANDWRITTEN);
    private static final float[] SAMPLE_SIZES = new float[]{26.0F, 26.0F, 26.0F, 32.0F, 32.0F};
    private final String title;

    public TextPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "text";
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
        Rect body = heading(area, this.title, I18n.get("lyrica.text.desc"), out);
        float leftW = body.w() - 20.0F - 320.0F;
        float x = body.x();
        out.add(new TextPreview(new Rect(x, body.y(), leftW, 176.0F)));
        float fontY = body.y() + 176.0F + 12.0F;
        out.add(new Label(new Rect(x, fontY, leftW, 16.0F), I18n.get("lyrica.text.font"), Fonts.Face.UI_BOLD, 13.0F, -789256));
        float gridY = fontY + 16.0F + 12.0F;
        Rect grid = new Rect(x, gridY, leftW, body.bottom() - gridY);
        Rect[] rows = grid.rows(2, 10.0F);

        for (int i = 0; i < 6; i++) {
            Rect cell = rows[i / 3].columns(3, 10.0F)[i % 3];
            out.add(i < FACES.size() ? fontCard(cell, i) : ownFontCard(cell));
        }

        ColorPopover popover = new ColorPopover();
        out.add(new TextControls(new Rect(body.right() - 320.0F, body.y(), 320.0F, body.h()), popover));
        out.add(popover);
    }

    static Rect heading(Rect area, String title, String description, List<Widget> out) {
        out.add(new Label(new Rect(area.x(), area.y(), area.w(), 27.0F), title, Fonts.Face.BOLD, 22.0F, -789256));
        out.add(new Label(new Rect(area.x(), area.y() + 31.0F, area.w(), 16.0F), description, Fonts.Face.UI, 13.0F, -5656899));
        float top = area.y() + 47.0F + 14.0F;
        return new Rect(area.x(), top, area.w(), area.bottom() - top);
    }

    private static Widget fontCard(Rect cell, int i) {
        FontChoice f = FACES.get(i);
        String key = "lyrica.text.font." + f.name().toLowerCase(Locale.ROOT);
        return new FontCard(
            cell, Fonts.of(f), SAMPLE_SIZES[i], I18n.get(key), I18n.get(key + "_sub"), () -> Session.get().look().font == f, () -> choose(f, ""), null
        );
    }

    private static Widget ownFontCard(Rect cell) {
        Session session = Session.get();
        Runnable folder = () -> session.openFolder(session.fontFolder());
        if (!Fonts.hasCustomFont()) {
            return new FontCard.Add(cell, folder).tooltip(I18n.get("lyrica.text.font.add_tip"));
        }

        String file = Fonts.customFontName();
        return new FontCard(
            cell,
            Fonts.Face.CUSTOM,
            26.0F,
            file,
            I18n.get("lyrica.text.font.yours"),
            () -> Session.get().look().font == FontChoice.CUSTOM,
            () -> choose(FontChoice.CUSTOM, file),
            folder
        );
    }

    private static void choose(FontChoice f, String customFile) {
        Look l = Session.get().look();
        TextControls.edit(l.font != f || !l.customFont.equals(customFile), x -> {
            x.font = f;
            x.customFont = customFile;
        });
    }
}
