package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.Window;
import io.github.m4ssivee.lyrica.client.Guard;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.fx.FxLayer;
import io.github.m4ssivee.lyrica.client.pvp.FightDraw;
import io.github.m4ssivee.lyrica.client.pvp.FightLine;
import io.github.m4ssivee.lyrica.client.pvp.PvpWatch;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.surface.SurfaceScanner;
import io.github.m4ssivee.lyrica.client.welcome.WelcomeScreen;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.SceneGate;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.client.compat.WorldPass;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.state.CameraRenderState;

@Environment(EnvType.CLIENT)
public final class SceneHost {
    private final StageScene stage = new StageScene();
    private final CinemaScene cinema = new CinemaScene();
    private final MinimalScene minimal = new MinimalScene();
    private final KineticScene kinetic = new KineticScene();
    private final SurfaceScanner scanner = new SurfaceScanner();
    private final GraffitiScene graffiti = new GraffitiScene(this.scanner);
    private final RemixScene remix = new RemixScene(this.scanner);
    private final FxLayer fx = new FxLayer();
    private static SceneHost current;
    private SceneRenderer active;

    public SceneHost() {
        current = this;
    }

    public static SceneHost current() {
        return current;
    }

    public FxLayer fx() {
        return this.fx;
    }

    public SurfaceScanner scanner() {
        return this.scanner;
    }

    public Canvas canvasInUse() {
        return this.active == this.remix ? this.remix.inUse() : this.graffiti.inUse();
    }

    public boolean lineFloats() {
        return this.active == this.remix ? this.remix.floating() : this.graffiti.floating();
    }

    private SceneRenderer pick(SceneKind kind) {
        SceneRenderer r = this.of(kind);
        if (r != this.active) {
            this.resetAll();
            this.active = r;
        }

        return r;
    }

    private void resetAll() {
        this.stage.reset();
        this.cinema.reset();
        this.minimal.reset();
        this.kinetic.reset();
        this.graffiti.reset();
        this.remix.reset();
    }

    private void clear() {
        if (this.active != null) {
            this.resetAll();
            this.active = null;
        }
    }

    public void clearCaches() {
        this.stage.clearCaches();
        this.cinema.clearCaches();
        this.minimal.clearCaches();
        this.kinetic.clearCaches();
        this.graffiti.clearCaches();
        this.remix.clearCaches();
    }

    private SceneRenderer of(SceneKind kind) {
        return switch (kind) {
            case CINEMA -> this.cinema;
            case MINIMAL -> this.minimal;
            case GRAFFITI -> this.graffiti;
            case KINETIC -> this.kinetic;
            case STAGE -> this.stage;
            case REMIX -> this.remix;
        };
    }

    private static boolean studioOpen() {
        return Mc.screen() instanceof StudioScreen || WelcomeScreen.isOpen();
    }

    public void tick(Minecraft mc) {
        Session s = Session.get();
        Guard.run("fx.tick", () -> this.fx.tick(mc));
        boolean inWorld = SceneGate.world(s.lyricsShown(), s.view().demo(), studioOpen());
        SceneKind kind = s.sceneKind();
        if (!(inWorld && kind != SceneKind.CINEMA && kind != SceneKind.MINIMAL && Guard.run("sky.probe", () -> SkyProbe.get().tick(mc, s.look(), s.view())))) {
            SkyProbe.get().reset();
        }

        if (!(kind.writesOnBlocks() && inWorld && Guard.run("surface.scan", () -> this.scanner.tick(mc, s.look())))) {
            Guard.run("surface.reset", this.scanner::reset);
        }
    }

    /** A scene that failed is cleared and stays off (Guard) until the next world join. */
    private void dropAfterFailure() {
        Guard.run("scene.clear", () -> {
            this.clear();
            this.fx.clear();
        });
    }

    public void world(WorldPass ctx) {
        String feature = "world." + Session.get().sceneKind().name().toLowerCase(java.util.Locale.ROOT);
        if (!Guard.run(feature, () -> this.worldUnsafe(ctx))) {
            this.dropAfterFailure();
        }
    }

    public void hud(GuiGraphics g, DeltaTracker delta) {
        String feature = "hud." + Session.get().sceneKind().name().toLowerCase(java.util.Locale.ROOT);
        if (!Guard.run(feature, () -> this.hudUnsafe(g, delta))) {
            this.dropAfterFailure();
        }
    }

    private void worldUnsafe(WorldPass ctx) {
        Session s = Session.get();
        PlaybackView v = s.view();
        this.fx.frame(s.look());
        if (!SceneGate.world(s.lyricsShown(), v.demo(), studioOpen())) {
            this.clear();
            this.fx.clear();
        } else {
            float b = PvpWatch.blend();
            if (b <= 0.0F) {
                SceneRenderer r = this.pick(s.sceneKind());
                r.world(ctx, v, s.look(), System.currentTimeMillis());
                this.fx.world(ctx, r.lines(), v, s.look(), s.sceneKind());
            } else {
                Settings st = s.settings();
                float a = sceneAlpha(st.fightStyle, b);
                if (a <= 0.004F) {
                    this.clear();
                    this.fx.clear();
                } else {
                    Minecraft mc = Minecraft.getInstance();
                    Window w = mc.getWindow();
                    CameraRenderState cam = ctx.camera();
                    FightDraw.begin(a, st.clearSpace, w.getGuiScaledWidth(), w.getGuiScaledHeight());
                    if (cam.orientation != null) {
                        double fov = Math.toRadians(mc.options.fov().get().intValue());
                        FightDraw.camera(cam.orientation, (float)(w.getHeight() / (2.0 * Math.tan(fov / 2.0))), Gui2D.guiScale());
                    }

                    try {
                        SceneRenderer r = this.pick(s.sceneKind());
                        r.world(ctx, v, s.look(), System.currentTimeMillis());
                        if (fightFx(st)) {
                            this.fx.world(ctx, r.lines(), v, s.look(), s.sceneKind());
                        } else {
                            this.fx.clear();
                        }
                    } finally {
                        FightDraw.end();
                    }
                }
            }
        }
    }

    private static float sceneAlpha(FightStyle style, float b) {
        return style == FightStyle.FADED ? 1.0F - 0.65F * b : 1.0F - b;
    }

    private static boolean fightFx(Settings st) {
        return !st.fightEffectsOff && st.clearSpace == 0;
    }

    private void hudUnsafe(GuiGraphics g, DeltaTracker delta) {
        Session s = Session.get();
        boolean welcome = WelcomeScreen.isOpen();
        boolean studio = studioOpen() && !welcome;
        if (!studio) {
            PlaybackView v = s.view();
            boolean cardHidden = s.sceneKind() == SceneKind.MINIMAL && ClipMode.hides(32);
            if (SceneGate.hud(s.lyricsShown(), v.demo() && !welcome, false) && !cardHidden) {
                float b = PvpWatch.blend();
                if (b <= 0.0F) {
                    SceneRenderer r = this.pick(s.sceneKind());
                    r.hud(g, v, s.look(), System.currentTimeMillis());
                    this.fx.hud(g, r.lines(), v, s.look(), s.sceneKind());
                } else {
                    Settings st = s.settings();
                    FightStyle style = st.fightStyle;
                    float a = sceneAlpha(style, b);
                    if (a > 0.004F) {
                        float k = style == FightStyle.FADED ? 1.0F - 0.3F * b : 1.0F;
                        Gui2D.push(g);
                        Gui2D.translate(g, g.guiWidth() / 2.0F, g.guiHeight() / 2.0F);
                        Gui2D.scale(g, k, k);
                        Gui2D.translate(g, -g.guiWidth() / 2.0F, -g.guiHeight() / 2.0F);
                        FightDraw.begin(a, st.clearSpace, g.guiWidth(), g.guiHeight());

                        try {
                            SceneRenderer r = this.pick(s.sceneKind());
                            r.hud(g, v, s.look(), System.currentTimeMillis());
                            if (fightFx(st)) {
                                this.fx.hud(g, r.lines(), v, s.look(), s.sceneKind());
                            }
                        } finally {
                            FightDraw.end();
                            Gui2D.pop(g);
                        }
                    } else {
                        this.clear();
                    }

                    FightLine.draw(g, v, s.look(), b, style == FightStyle.SMALL_LINE, st.clearSpace, PvpWatch.fightAgeMs());
                }
            } else {
                this.clear();
            }
        }
    }
}
