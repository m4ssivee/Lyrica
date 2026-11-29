package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.core.WordEmphasis;
import io.github.m4ssivee.lyrica.core.fx.IconLife;
import io.github.m4ssivee.lyrica.core.fx.IconPlace;
import io.github.m4ssivee.lyrica.core.fx.IconSpot;
import io.github.m4ssivee.lyrica.core.fx.Intensity;
import io.github.m4ssivee.lyrica.core.fx.IntensityGate;
import io.github.m4ssivee.lyrica.core.fx.Pulse;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class FxLayer {
    public static final boolean CAMERA_KICK_READY = false;
    public static final String CAMERA_KICK_REASON = "lyrica.fx.camera_kick_later";
    private static final float ICON_LIGHTEN = 0.6F;
    private static final float PULSE_PEAK = 0.1F;
    private static final long WHILE_SHOWN = 2305843009213693951L;
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static final boolean DEV = Boolean.getBoolean("lyrica.dev");
    public static boolean devNoGate;
    private final FrameMeter meter = new FrameMeter();
    private final IntensityGate gate = new IntensityGate();
    private final IconDraw quads = new IconDraw();
    private final ClassicParticles particles = new ClassicParticles();
    private final LineFx[] lines = new LineFx[8];
    private final SpotFinder spots = new SpotFinder();
    private final Vector3f at = new Vector3f();
    private Intensity.Levels levels = Intensity.of(70, 0, 0);
    private int particleSetting;
    private int lastStep;
    private long lastLogNs;
    private Object source;
    private Set<String> hooks = Set.of();
    private boolean failed;
    private IconPlace place;
    private SceneKind kind;
    private int themeMask;
    private long frame;
    private float pulse;
    private int pulseRgb;

    public FxLayer() {
        for (int i = 0; i < this.lines.length; i++) {
            this.lines[i] = new LineFx();
        }
    }

    public void tick(Minecraft mc) {
        if (!this.failed) {
            try {
                this.particleSetting = mc.options.particles().get().ordinal();
                this.particles.tick(mc);
            } catch (RuntimeException | LinkageError e) {
                this.fail(e);
            }
        }
    }

    private void fail(Throwable e) {
        if (!this.failed) {
            this.failed = true;
            LOGGER.warn("Lyrica effects turned off after an error", e);
        }
    }

    public void frame(Look look) {
        if (!this.failed) {
            try {
                this.frameUnsafe(look);
            } catch (RuntimeException | LinkageError e) {
                this.fail(e);
            }
        }
    }

    private void frameUnsafe(Look look) {
        long now = System.nanoTime();
        this.meter.frame(now);
        int step = this.gate.step(this.meter.avgMs(), now / 1000000L);
        if (DEV && (step != this.lastStep || now - this.lastLogNs > 10000000000L)) {
            this.lastLogNs = now;
            LOGGER.info("Effects: {} ms per frame, step {}", String.format("%.1f", this.meter.avgMs()), step);
            this.lastStep = step;
        }

        this.levels = Intensity.of(ClipMode.intensity(look.showIntensity), DEV && devNoGate ? 0 : step, this.particleSetting);
        this.pulse = 0.0F;
        this.frame++;
    }

    public Intensity.Levels levels() {
        return this.levels;
    }

    public float avgFrameMs() {
        return this.meter.avgMs();
    }

    public void clear() {
        if (!this.failed) {
            for (LineFx f : this.lines) {
                f.text = null;
            }

            this.pulse = 0.0F;
            this.particles.clear();
        }
    }

    public void world(WorldRenderContext ctx, LineBox.Set boxes, PlaybackView v, Look look, SceneKind kind) {
        if (!this.failed) {
            try {
                this.worldUnsafe(ctx, boxes, v, look, kind);
            } catch (RuntimeException | LinkageError e) {
                this.fail(e);
            }
        }
    }

    private void worldUnsafe(WorldRenderContext ctx, LineBox.Set boxes, PlaybackView v, Look look, SceneKind kind) {
        if (boxes != null && kind != SceneKind.MINIMAL && kind != SceneKind.CINEMA) {
            this.follow(v, look, kind);
            this.quads.begin(ctx.commandQueue());
            long pos = v.positionMs();
            int accent = IconDraw.lighten(LyricText.highlight(look, v.palette()), 0.6F);
            float guiScale = guiScale();
            Vec3 camPos = ctx.worldState().cameraRenderState.pos;

            for (int i = 0; i < boxes.size(); i++) {
                LineBox b = boxes.get(i);
                LineFx fx = this.of(b, v, look);
                if (fx != null && !b.hud && !(b.alpha <= 0.004F)) {
                    int rgb = b.tint >= 0 ? b.tint : accent;
                    long t = pos - fx.wordStartMs;
                    boolean oneWord = b.word >= 0;
                    float a = oneWord && b.word != fx.word ? 0.0F : iconAlpha(fx, look, t, oneWord) * b.alpha;
                    if (a > 0.004F && this.spot(fx, b, boxes, look) != null) {
                        IconSpot.Spot s = fx.spot;
                        float k = s.size() * IconLife.scale(t);
                        this.quads
                            .world(
                                b.plane,
                                b.depthTested,
                                IconDraw.icon(fx.theme, k * b.pxPerUnit),
                                s.x() + SpotFinder.followDx(b, s),
                                -(s.y() + IconLife.floatDy(t, b.cap)),
                                k,
                                k,
                                s.tiltDeg(),
                                IconDraw.argb(rgb, a)
                            );
                    }

                    if (look.chorusBurst && fx.sparks != null) {
                        BurstDraw.world(this.quads, b, fx.sparks, pos - fx.startMs, this.levels.burst(), rgb, guiScale);
                    }

                    if (look.blockGlow && b.current && b.depthTested) {
                        GlowDraw.world(this.quads, b, v.fills(), this.levels.glow(), LyricText.highlight(look, v.palette()));
                    }

                    if (t < 0L) {
                        fx.particlesSent = false;
                    }

                    if (look.classicParticles && fx.word >= 0 && !fx.particlesSent && t >= 0L) {
                        fx.particlesSent = true;
                        if (t < 500L && camPos != null) {
                            GlowDraw.wordCentre(b, fx.word, this.at);
                            b.plane.transformPosition(this.at);
                            this.particles
                                .queue(fx.theme, camPos.x + this.at.x, camPos.y + this.at.y, camPos.z + this.at.z, Math.round(6.0F * this.levels.particles()));
                        }
                    }

                    this.pulse(fx, look, pos, rgb);
                }
            }
        }
    }

    public void hud(GuiGraphics g, LineBox.Set boxes, PlaybackView v, Look look, SceneKind kind) {
        if (!this.failed) {
            try {
                this.hudUnsafe(g, boxes, v, look, kind);
            } catch (RuntimeException | LinkageError e) {
                this.fail(e);
            }
        }
    }

    private void hudUnsafe(GuiGraphics g, LineBox.Set boxes, PlaybackView v, Look look, SceneKind kind) {
        if (kind != SceneKind.MINIMAL) {
            if (kind == SceneKind.CINEMA && boxes != null) {
                this.follow(v, look, kind);
                long pos = v.positionMs();
                int accent = IconDraw.lighten(LyricText.highlight(look, v.palette()), 0.6F);

                for (int i = 0; i < boxes.size(); i++) {
                    LineBox b = boxes.get(i);
                    LineFx fx = this.of(b, v, look);
                    if (fx != null && b.hud && !(b.alpha <= 0.004F)) {
                        long t = pos - fx.wordStartMs;
                        float a = iconAlpha(fx, look, t, false) * b.alpha;
                        if (a > 0.004F && this.spot(fx, b, boxes, look) != null) {
                            IconSpot.Spot s = fx.spot;
                            float k = s.size() * IconLife.scale(t);
                            IconDraw.hud(
                                g,
                                IconDraw.icon(fx.theme, k * guiScale()),
                                s.x() + SpotFinder.followDx(b, s),
                                -(s.y() + IconLife.floatDy(t, b.cap)),
                                k,
                                k,
                                s.tiltDeg(),
                                IconDraw.argb(accent, a)
                            );
                        }

                        this.pulse(fx, look, pos, accent);
                    }
                }
            }

            float a = 0.1F * this.levels.pulse() * Math.min(1.0F, this.pulse);
            if (a > 0.002F) {
                PulseHud.draw(g, this.pulseRgb, a);
            }
        }
    }

    private void follow(PlaybackView v, Look look, SceneKind kind) {
        if (v.lyrics() != this.source || kind != this.kind || look.iconPlace != this.place || look.themeMask != this.themeMask) {
            this.kind = kind;
            this.clear();
            if (v.lyrics() != this.source) {
                this.hooks = v.lyrics() == null ? Set.of() : WordEmphasis.hookWords(v.lyrics());
            }

            this.source = v.lyrics();
            this.place = look.iconPlace;
            this.themeMask = look.themeMask;
        }
    }

    private static float iconAlpha(LineFx fx, Look look, long t, boolean whileShown) {
        return look.wordIcons && fx.word >= 0
            ? Math.clamp(look.iconOpacity, 10, 100) / 100.0F * IconLife.alpha(t, whileShown ? 2305843009213693951L : fx.wordMs)
            : 0.0F;
    }

    private static float guiScale() {
        return Minecraft.getInstance().getWindow().getGuiScale();
    }

    private IconSpot.Spot spot(LineFx fx, LineBox b, LineBox.Set boxes, Look look) {
        if (!fx.spotDone) {
            fx.spotDone = true;
            fx.spot = this.spots.place(fx, b, boxes, look);
        }

        return fx.spot;
    }

    private void pulse(LineFx fx, Look look, long pos, int rgb) {
        if (look.screenPulse) {
            float s = 0.0F;
            if (fx.word >= 0) {
                s = Pulse.strength(pos - fx.wordStartMs, fx.keyWord);
            }

            if (fx.key >= 0 && fx.key != fx.word) {
                s = Math.max(s, Pulse.strength(pos - fx.keyStartMs, true));
            }

            if (fx.chorus) {
                s = Math.max(s, Pulse.strength(pos - fx.startMs, true));
            }

            if (s > this.pulse) {
                this.pulse = s;
                this.pulseRgb = rgb;
            }
        }
    }

    private LineFx of(LineBox b, PlaybackView v, Look look) {
        LineFx oldest = this.lines[0];

        for (LineFx f : this.lines) {
            if (f.is(b)) {
                f.seenFrame = this.frame;
                return f;
            }

            if (f.seenFrame < oldest.seenFrame) {
                oldest = f;
            }
        }

        if (b.current && b.text != null && !b.text.isEmpty()) {
            oldest.start(b, v, look, this.hooks);
            oldest.seenFrame = this.frame;
            return oldest;
        } else {
            return null;
        }
    }
}
