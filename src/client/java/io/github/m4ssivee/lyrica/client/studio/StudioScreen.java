package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.compat.InputScreen;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.Input;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.pages.ClipPage;
import io.github.m4ssivee.lyrica.client.studio.pages.EffectsPage;
import io.github.m4ssivee.lyrica.client.studio.pages.MotionPage;
import io.github.m4ssivee.lyrica.client.studio.pages.PvpPage;
import io.github.m4ssivee.lyrica.client.studio.pages.ScenesPage;
import io.github.m4ssivee.lyrica.client.studio.pages.SoonPage;
import io.github.m4ssivee.lyrica.client.studio.pages.SurfacesPage;
import io.github.m4ssivee.lyrica.client.studio.pages.SyncPage;
import io.github.m4ssivee.lyrica.client.studio.pages.TextPage;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Tooltip;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.ui.Fit;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class StudioScreen extends InputScreen {
    private static final int DIM = -1727460590;
    private static final Rect WINDOW = new Rect(52.0F, 36.0F, 1176.0F, 648.0F);
    private static final Rect RAIL = new Rect(53.0F, 37.0F, 204.0F, 646.0F);
    private static final Rect TOP_BAR = new Rect(281.0F, 57.0F, 922.0F, 44.0F);
    private static final Rect CARD = new Rect(281.0F, 117.0F, 922.0F, 138.0F);
    private static final Rect PAGE = new Rect(281.0F, 271.0F, 922.0F, 390.0F);
    private static final Rect TALL_PAGE = new Rect(281.0F, 117.0F, 922.0F, 544.0F);
    private final List<Page> pages;
    private final Tooltip tooltip = new Tooltip();
    private Page page;
    private Page pending;
    private boolean dirty;
    private TopBar topBar;
    private Panel root;
    private Fit fit = Fit.of(1, 1);
    private String query = "";
    private boolean windowActive = true;

    public StudioScreen(Page first) {
        super(Component.translatable("lyrica.studio.title"));
        StudioScreen.Nav nav = new StudioScreen.Nav() {
            @Override
            public void open(String pageId) {
                StudioScreen.this.pages.stream().filter(p -> p.id().equals(pageId) && p.available()).findFirst().ifPresent(p -> StudioScreen.this.pending = p);
            }

            @Override
            public void rebuild() {
                StudioScreen.this.dirty = true;
            }
        };
        this.pages = pages(nav);
        this.page = this.pages.stream().filter(p -> p.id().equals(first.id()) && p.available()).findFirst().orElse(this.pages.get(0));
        this.page.opened();
    }

    public static List<Page> defaultPages() {
        List<Page> out = new ArrayList<>();

        for (String id : Rail.LOOK) {
            out.add(Page.empty(id, I18n.get("lyrica.studio.page." + id), isBuilt(id)));
        }

        for (String id : Rail.SONG) {
            out.add(Page.empty(id, I18n.get("lyrica.studio.page." + id), isBuilt(id)));
        }

        return out;
    }

    private static List<Page> pages(StudioScreen.Nav nav) {
        List<Page> out = new ArrayList<>();

        for (Page p : defaultPages()) {
            out.add(switch (p.id()) {
                case "scenes" -> new ScenesPage(nav, p.title());
                case "text" -> new TextPage(p.title());
                case "sync" -> new SyncPage(p.title());
                case "surfaces" -> new SurfacesPage(nav, p.title());
                case "motion" -> new MotionPage(p.title());
                case "effects" -> new EffectsPage(p.title());
                case "clip" -> new ClipPage(p.title());
                case "pvp" -> new PvpPage(p.title());
                default -> new SoonPage(p.id(), p.title(), I18n.get("lyrica.studio.soon"), p.available());
            });
        }

        return List.copyOf(out);
    }

    private static boolean isBuilt(String id) {
        return id.equals("scenes")
            || id.equals("text")
            || id.equals("surfaces")
            || id.equals("motion")
            || id.equals("effects")
            || id.equals("sync")
            || id.equals("clip")
            || id.equals("pvp");
    }

    @Override
    protected void init() {
        this.fit = Fit.of(this.width, this.height);
        this.root = Panel.window(WINDOW);
        this.root.add(new Rail(RAIL, this.pages, this.page.id(), p -> this.pending = p));
        this.topBar = this.root
            .add(
                new TopBar(
                    TOP_BAR,
                    () -> this.query,
                    q -> this.query = q,
                    hit -> this.pending = this.pages.stream().filter(p -> p.id().equals(hit.pageId())).findFirst().orElse(this.page),
                    () -> Session.get().canUndo(),
                    () -> {
                        if (Session.get().undo()) {
                            this.dirty = true;
                        }
                    },
                    this::onClose
                )
            );
        Rect pageArea = PAGE;
        if (this.page.showsSongCard()) {
            this.root.add(new NowPlayingCard(CARD));
        } else {
            pageArea = TALL_PAGE;
        }

        Panel area = this.root.add(new Panel(pageArea, 0.0F, 0, 0));
        List<Widget> widgets = new ArrayList<>();
        this.page.build(pageArea, widgets);
        widgets.forEach(area::add);
        this.root.add(this.topBar.results(id -> this.pages.stream().filter(p -> p.id().equals(id)).findFirst().map(Page::title).orElse(id)));
    }

    private double[] design(double x, double y) {
        return new double[]{this.fit.toDesignX(x), this.fit.toDesignY(y)};
    }

    private boolean hidden() {
        return this.width <= 0 || this.height <= 0 || this.fit.scale() <= 0.0F;
    }

    @Override
    //? if >=26.1 {
    /*public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        Draw.blurBehind(g);
        g.fill(0, 0, this.width, this.height, -1727460590);
    }

    @Override
    //? if >=26.1 {
    /*public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        this.backgroundBeforeRender(g, mouseX, mouseY, delta);
        if (this.pending != null) {
            this.page = this.pending;
            this.pending = null;
            this.dirty = true;
            this.page.opened();
        }

        if (this.dirty) {
            this.dirty = false;
            this.rebuildWidgets();
        }

        if (!this.hidden()) {
            long now = Util.getMillis();
            Minecraft mc = Minecraft.getInstance();
            double[] m = this.design(mc.mouseHandler.getScaledXPos(mc.getWindow()), mc.mouseHandler.getScaledYPos(mc.getWindow()));
            Gui2D.push(g);
            Gui2D.translate(g, this.fit.offsetX(), this.fit.offsetY());
            Gui2D.scale(g, this.fit.scale(), this.fit.scale());
            this.root.render(g, m[0], m[1], now);
            this.tooltip.update(this.root.childAt(m[0], m[1]), now);
            this.tooltip.render(g, now);
            Gui2D.pop(g);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.hidden()) {
            return false;
        }

        double[] m = this.design(event.x(), event.y());
        Session.get().beginGesture();
        return this.root.mouseClicked(m[0], m[1], event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.hidden()) {
            return false;
        }

        double[] m = this.design(event.x(), event.y());
        return this.root.mouseDragged(m[0], m[1], event.button()) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        Session.get().endGesture();
        if (this.hidden()) {
            return false;
        }

        double[] m = this.design(event.x(), event.y());
        return this.root.mouseReleased(m[0], m[1], event.button()) || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (this.hidden()) {
            return false;
        }

        double[] m = this.design(x, y);
        return this.root.mouseScrolled(m[0], m[1], vertical) || super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean command = (event.modifiers() & Input.SHORTCUT) != 0;
        if (command && event.key() == InputConstants.KEY_K) {
            this.root.setFocused(false);
            this.topBar.focusSearch();
            return true;
        } else {
            return this.root.keyPressed(event.key(), Input.scancode(event), event.modifiers()) || super.keyPressed(event);
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return this.root.charTyped(event.codepoint(), Input.modifiers(event)) || super.charTyped(event);
    }

    @Override
    public void tick() {
        boolean active = Minecraft.getInstance().isWindowActive();
        if (active && !this.windowActive) {
            Session.get().studioRegainedFocus();
        }

        this.windowActive = active;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Environment(EnvType.CLIENT)
    public interface Nav {
        void open(String pageId);

        void rebuild();
    }
}
