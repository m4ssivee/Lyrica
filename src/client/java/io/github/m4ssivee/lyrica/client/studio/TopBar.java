package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.TextField;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.SettingSearch;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class TopBar extends Panel {
    private static final float GAP = 10.0F;
    private static final float LABEL = 13.0F;
    private final TopBar.Search search;
    private final Button undo;
    private final Button tryIt;
    private final Button close;
    private final Supplier<String> query;
    private final Consumer<String> setQuery;
    private final BooleanSupplier canUndo;
    private final Consumer<SettingSearch.Hit> choose;
    private final String undoLabel = I18n.get("lyrica.studio.undo");
    private final String tryLabel = I18n.get("lyrica.studio.try");
    private final String shortcut = I18n.get("lyrica.studio.search_key");

    TopBar(
        Rect bounds,
        Supplier<String> query,
        Consumer<String> setQuery,
        Consumer<SettingSearch.Hit> choose,
        BooleanSupplier canUndo,
        Runnable onUndo,
        Runnable onClose
    ) {
        super(bounds, 0.0F, 0, 0);
        this.query = query;
        this.setQuery = setQuery;
        this.canUndo = canUndo;
        this.choose = choose;
        float h = bounds.h();
        float y = bounds.y();
        float closeX = bounds.right() - h;
        float tryW = 38.0F + Draw.width(Fonts.Face.UI_BOLD, this.tryLabel, 13.0F) + 16.0F;
        float tryX = closeX - 10.0F - tryW;
        float undoW = 39.0F + Draw.width(Fonts.Face.UI_BOLD, this.undoLabel, 13.0F) + 15.0F;
        float undoX = tryX - 10.0F - undoW;
        this.search = this.add(new TopBar.Search(new Rect(bounds.x(), y, undoX - 10.0F - bounds.x(), h), I18n.get("lyrica.studio.search"), query, setQuery));
        this.undo = this.add(new Button(new Rect(undoX, y, undoW, h), "", onUndo));
        this.undo.tooltip(I18n.get("lyrica.studio.undo_tip"));
        this.tryIt = this.add(new Button(new Rect(tryX, y, tryW, h), "", Button.Style.PRIMARY, onClose));
        this.tryIt.tooltip(I18n.get("lyrica.studio.try_tip"));
        this.close = this.add(new Button(new Rect(closeX, y, h, h), "", onClose));
        this.close.tooltip(I18n.get("lyrica.studio.close"));
    }

    void focusSearch() {
        this.search.setFocused(true);
    }

    TopBar.Results results(Function<String, String> pageTitle) {
        return new TopBar.Results(this.search, this.query, pageTitle, this::pick);
    }

    private void pick(SettingSearch.Hit hit) {
        this.setQuery.accept("");
        this.search.setFocused(false);
        this.choose.accept(hit);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (this.search.isFocused()) {
            String q = this.query.get();
            if ((key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && !q.isBlank()) {
                List<SettingSearch.Hit> hits = SettingSearch.find(q);
                if (!hits.isEmpty()) {
                    this.pick(hits.get(0));
                }

                return true;
            }

            if (key == InputConstants.KEY_ESCAPE && !q.isEmpty()) {
                this.setQuery.accept("");
                this.search.setFocused(false);
                return true;
            }
        }

        return super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        super.render(g, mx, my, nowMs);
        Rect s = this.search.bounds;
        if (!this.search.isFocused() && this.query.get().isEmpty()) {
            float chipW = Draw.width(Fonts.Face.UI_BOLD, this.shortcut, 11.0F) + 14.0F;
            Rect chip = new Rect(s.right() - 15.0F - chipW, s.centerY() - 9.5F, chipW, 19.0F);
            Draw.rounded(g, chip, 6.0F, Theme.white(0.08F));
            Draw.text(g, Fonts.Face.UI_BOLD, this.shortcut, chip.x() + 7.0F, chip.centerY() - 5.5F, 11.0F, -3551782);
        }

        Rect u = this.undo.bounds;
        int undoColor = this.canUndo.getAsBoolean() ? -789256 : Theme.fade(-789256, 0.4F);
        StudioDraw.icon(g, StudioDraw.Icon.UNDO, u.x() + 15.0F, u.centerY() - 8.0F, 16.0F, undoColor);
        Draw.text(g, Fonts.Face.UI_BOLD, this.undoLabel, u.x() + 39.0F, u.centerY() - 6.5F, 13.0F, undoColor);
        Rect t = this.tryIt.bounds;
        StudioDraw.icon(g, StudioDraw.Icon.PLAY, t.x() + 16.0F, t.centerY() - 7.0F, 14.0F, -15069946);
        Draw.text(g, Fonts.Face.UI_BOLD, this.tryLabel, t.x() + 38.0F, t.centerY() - 6.5F, 13.0F, -15069946);
        Rect c = this.close.bounds;
        StudioDraw.icon(g, StudioDraw.Icon.CLOSE, c.centerX() - 7.0F, c.centerY() - 7.0F, 14.0F, -789256);
    }

    @Environment(EnvType.CLIENT)
    static final class Results extends Widget {
        private static final float ROW = 36.0F;
        private static final float PAD = 6.0F;
        private final TopBar.Search search;
        private final Supplier<String> query;
        private final Function<String, String> pageTitle;
        private final Consumer<SettingSearch.Hit> pick;
        private final Anim[] hovers = new Anim[8];
        private String lastQuery;
        private List<SettingSearch.Hit> hits = List.of();

        private Results(TopBar.Search search, Supplier<String> query, Function<String, String> pageTitle, Consumer<SettingSearch.Hit> pick) {
            super(search.bounds);
            this.search = search;
            this.query = query;
            this.pageTitle = pageTitle;
            this.pick = pick;

            for (int i = 0; i < this.hovers.length; i++) {
                this.hovers[i] = new Anim(0.0F);
            }
        }

        private boolean open() {
            return this.search.isFocused() && !this.query.get().isBlank();
        }

        private void refresh() {
            String q = this.query.get();
            if (!q.equals(this.lastQuery)) {
                this.lastQuery = q;
                this.hits = SettingSearch.find(q);
            }

            Rect s = this.search.bounds;
            this.bounds = new Rect(s.x(), s.bottom() + 6.0F, s.w(), Math.max(1, this.hits.size()) * 36.0F + 12.0F);
        }

        private Rect row(int i) {
            return new Rect(this.bounds.x() + 6.0F, this.bounds.y() + 6.0F + i * 36.0F, this.bounds.w() - 12.0F, 36.0F);
        }

        @Override
        public boolean contains(double mx, double my) {
            return this.open() && super.contains(mx, my);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            if (this.open()) {
                this.refresh();
                Gui2D.nextStratum(g);
                Draw.rounded(g, this.bounds.inset(-1.0F), 14.0F, 1711276032);
                Draw.rounded(g, this.bounds, 14.0F, -15065555);
                Draw.ring(g, this.bounds, 14.0F, 1.0F, Theme.white(0.12F));
                if (this.hits.isEmpty()) {
                    Rect r = this.row(0);
                    Draw.text(g, Fonts.Face.UI, I18n.get("lyrica.studio.no_match"), r.x() + 12.0F, r.centerY() - 6.5F, 13.0F, -5656899);
                } else {
                    for (int i = 0; i < this.hits.size(); i++) {
                        Rect r = this.row(i);
                        this.hovers[i].target(r.contains(mx, my) ? 1.0F : 0.0F);
                        float h = this.hovers[i].get(nowMs);
                        if (i == 0 || h > 0.0F) {
                            Draw.rounded(g, r, 9.0F, Theme.white(i == 0 ? 0.05F + 0.05F * h : 0.08F * h));
                        }

                        SettingSearch.Hit hit = this.hits.get(i);
                        Draw.text(g, Fonts.Face.UI_BOLD, hit.label(), r.x() + 12.0F, r.centerY() - 6.5F, 13.0F, -789256);
                        String page = this.pageTitle.apply(hit.pageId());
                        Draw.text(g, Fonts.Face.UI, page, r.right() - 12.0F - Draw.width(Fonts.Face.UI, page, 12.0F), r.centerY() - 6.0F, 12.0F, -5656899);
                    }
                }
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                for (int i = 0; i < this.hits.size(); i++) {
                    if (this.row(i).contains(mx, my)) {
                        this.pick.accept(this.hits.get(i));
                        break;
                    }
                }

                return true;
            } else {
                return false;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Search extends TextField {
        Search(Rect bounds, String placeholder, Supplier<String> get, Consumer<String> set) {
            super(bounds, placeholder, get, set);
        }

        boolean isFocused() {
            return this.focused;
        }
    }
}
