package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.scene.SceneHost;
import io.github.m4ssivee.lyrica.client.surface.SurfaceScanner;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.Contrast;
import io.github.m4ssivee.lyrica.core.surface.Side;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class SurfacesScan {
    private static final long REFRESH_MS = 500L;
    private static final int MAX_DRAWN = 60;
    private static final int WALL = 0;
    private static final int FLOOR = 1;
    private static final int CEILING = 2;
    private static final int OTHER = Theme.white(0.4F);
    private final int[] kind = new int[61];
    private final double[] x0 = new double[61];
    private final double[] z0 = new double[61];
    private final double[] x1 = new double[61];
    private final double[] z1 = new double[61];
    private int count;
    private boolean lastInUse;
    private final int[] order = new int[1024];
    private long takenMs;
    private boolean taken;
    private boolean live;
    private int range = 16;
    private String rangeText = I18n.get("lyrica.surfaces.blocks", 16);
    private final String nothing = I18n.get("lyrica.surfaces.nothing");
    private final String floating = I18n.get("lyrica.surfaces.floating");
    private final String yours = I18n.get("lyrica.surfaces.color.yours");
    private final String none = "—";
    private final String[] kinds = new String[]{
        I18n.get("lyrica.surfaces.kind.wall"), I18n.get("lyrica.surfaces.kind.floor"), I18n.get("lyrica.surfaces.kind.ceiling")
    };
    private final String[] values = new String[]{"0", this.nothing, "—"};

    Widget map(Rect bounds) {
        return new SurfacesScan.MapCard(bounds);
    }

    Widget tile(Rect bounds, int which) {
        return new SurfacesScan.Tile(bounds, which);
    }

    private void refresh(long nowMs) {
        if (!this.taken || nowMs - this.takenMs >= 500L || nowMs < this.takenMs) {
            this.taken = true;
            this.takenMs = nowMs;
            this.count = 0;
            this.lastInUse = false;
            Session session = Session.get();
            if (this.range != session.look().scanRange) {
                this.range = session.look().scanRange;
                this.rangeText = I18n.get("lyrica.surfaces.blocks", this.range);
            }

            boolean fromBlocks = session.look().colorFromBlocks;
            Minecraft mc = Minecraft.getInstance();
            SceneHost host = SceneHost.current();
            LocalPlayer player = mc.player;
            this.live = host != null && player != null && session.sceneKind().writesOnBlocks();
            if (this.live && host.scanner().belongsTo(mc.level)) {
                SurfaceScanner scanner = host.scanner();
                List<Canvas> canvases = scanner.canvases();
                int[] scores = scanner.scores();
                Canvas inUse = host.canvasInUse();
                int n = Math.min(canvases.size(), this.order.length);
                int i = 0;

                while (i < n) {
                    this.order[i] = i++;
                }

                i = Math.min(60, n);

                for (int a = 0; a < i; a++) {
                    int best = a;

                    for (int b = a + 1; b < n; b++) {
                        if (score(scores, this.order[b]) > score(scores, this.order[best])) {
                            best = b;
                        }
                    }

                    int t = this.order[a];
                    this.order[a] = this.order[best];
                    this.order[best] = t;
                    this.put(canvases.get(this.order[a]));
                }

                if (inUse != null) {
                    this.put(inUse);
                    this.lastInUse = true;
                }

                this.values[0] = Integer.toString(canvases.size());
                if (host.lineFloats()) {
                    this.values[1] = this.floating;
                } else if (inUse != null) {
                    double dx = inUse.centerX() - player.getX();
                    double dy = inUse.centerY() - player.getY();
                    double dz = inUse.centerZ() - player.getZ();
                    long d = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
                    String away = d == 1L ? I18n.get("lyrica.surfaces.away_one") : I18n.get("lyrica.surfaces.away", d);
                    this.values[1] = I18n.get("lyrica.surfaces.on", this.kinds[inUse.side().kind().ordinal()], away);
                } else {
                    this.values[1] = this.nothing;
                }

                this.values[2] = !fromBlocks ? this.yours : (inUse == null ? "—" : I18n.get(Contrast.label(inUse.avgColor())));
            } else {
                this.values[0] = "0";
                this.values[1] = this.nothing;
                this.values[2] = fromBlocks ? "—" : this.yours;
            }
        }
    }

    private static int score(int[] scores, int i) {
        return i < scores.length ? scores[i] : 0;
    }

    private void put(Canvas c) {
        int i = this.count++;
        double u0 = c.u0();
        double u1 = c.u0() + c.w();
        double v0 = c.v0();
        double v1 = c.v0() + c.h();
        switch (c.side()) {
            case NORTH:
            case SOUTH:
                this.set(i, 0, u0, c.centerZ(), u1, c.centerZ());
                break;
            case WEST:
            case EAST:
                this.set(i, 0, c.centerX(), u0, c.centerX(), u1);
                break;
            case UP:
            case DOWN:
                this.set(i, c.side().kind() == Side.Kind.FLOOR ? 1 : 2, u0, v0, u1, v1);
        }
    }

    private void set(int i, int k, double ax, double az, double bx, double bz) {
        this.kind[i] = k;
        this.x0[i] = Math.min(ax, bx);
        this.z0[i] = Math.min(az, bz);
        this.x1[i] = Math.max(ax, bx);
        this.z1[i] = Math.max(az, bz);
    }

    @Environment(EnvType.CLIENT)
    private final class MapCard extends Widget {
        private static final float PAD = 14.0F;
        private static final float STROKE = 3.0F;
        private final String liveText = I18n.get("lyrica.surfaces.live");
        private final String north = "N";
        private final String rangeCaption = I18n.get("lyrica.surfaces.legend.range");
        private final String[] legend = new String[]{
            I18n.get("lyrica.surfaces.legend.in_use"),
            I18n.get("lyrica.surfaces.walls"),
            I18n.get("lyrica.surfaces.floors"),
            I18n.get("lyrica.surfaces.ceilings")
        };
        private final Rect sq;
        private final Rect rangeRing;
        private final Rect halfRing;
        private final Rect pill;
        private final Rect halo;
        private final Rect ceilingIcon;
        private final float northX;
        private final float captionX;
        private final float liveX;
        private String measured;
        private float rangeW;

        MapCard(Rect bounds) {
            super(bounds);
            float side = bounds.h() - 28.0F;
            this.sq = new Rect(bounds.centerX() - side / 2.0F, bounds.y() + 14.0F, side, side);
            this.rangeRing = this.sq.inset(2.0F);
            this.halfRing = this.sq.inset(side / 4.0F + 1.0F);
            this.pill = new Rect(bounds.x() + 14.0F, bounds.y() + 12.0F, Draw.width(Fonts.Face.UI_BOLD, this.liveText, 11.0F) + 18.0F, 22.0F);
            this.liveX = this.pill.x() + 9.0F;
            this.halo = new Rect(this.sq.centerX() - 15.0F, this.sq.centerY() - 15.0F, 30.0F, 30.0F);
            this.northX = this.sq.centerX() - Draw.width(Fonts.Face.UI_BOLD, "N", 11.0F) / 2.0F;
            this.ceilingIcon = new Rect(bounds.x() + 17.0F, bounds.bottom() - 16.0F - 22.0F + 11.0F - 5.0F, 12.0F, 10.0F);
            this.captionX = bounds.right() - 16.0F - Draw.width(Fonts.Face.UI, this.rangeCaption, 12.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            SurfacesScan.this.refresh(nowMs);
            float side = this.sq.w();
            float cx = this.sq.centerX();
            float cy = this.sq.centerY();
            Draw.gradient(g, this.bounds, 16.0F, -15065037, -15526107, false);
            Draw.ring(g, this.bounds, 16.0F, 1.0F, Theme.white(0.07F));
            Draw.rounded(g, this.sq, 12.0F, Theme.white(0.03F));
            Draw.ring(g, this.sq, 12.0F, 1.0F, Theme.white(0.08F));
            Draw.ring(g, this.rangeRing, side / 2.0F, 1.0F, Theme.white(0.1F));
            Draw.ring(g, this.halfRing, side / 4.0F, 1.0F, Theme.white(0.08F));
            Draw.fill(g, cx - 0.5F, this.sq.y() + 8.0F, 1.0F, side - 16.0F, Theme.white(0.04F));
            Draw.fill(g, this.sq.x() + 8.0F, cy - 0.5F, side - 16.0F, 1.0F, Theme.white(0.04F));
            Draw.text(g, Fonts.Face.UI_BOLD, "N", this.northX, this.sq.y() + 6.0F, 11.0F, -5656899);
            LocalPlayer p = Minecraft.getInstance().player;
            if (SurfacesScan.this.live && p != null) {
                float k = side / 2.0F / Math.max(1, SurfacesScan.this.range);
                double px = p.getX();
                double pz = p.getZ();

                for (int i = 0; i < SurfacesScan.this.count; i++) {
                    this.drawShape(
                        g,
                        k,
                        i,
                        (float)(SurfacesScan.this.x0[i] - px),
                        (float)(SurfacesScan.this.z0[i] - pz),
                        (float)(SurfacesScan.this.x1[i] - px),
                        (float)(SurfacesScan.this.z1[i] - pz),
                        SurfacesScan.this.lastInUse && i == SurfacesScan.this.count - 1
                    );
                }

                Draw.rounded(g, this.halo, 15.0F, Theme.alpha(-34235, 0.2F));
                SurfacesScan.PlayerArrow.draw(g, cx, cy, p.getYRot());
            }

            Draw.rounded(g, this.pill, 11.0F, -1207301102);
            Draw.text(g, Fonts.Face.UI_BOLD, this.liveText, this.liveX, this.pill.centerY() - 5.5F, 11.0F, -12104);
            float lx = this.bounds.x() + 16.0F;
            float ly = this.bounds.bottom() - 16.0F - 88.0F;

            for (int i = 0; i < this.legend.length; i++) {
                float y = ly + i * 22 + 11.0F;
                int color = i == 0 ? -34235 : SurfacesScan.OTHER;
                switch (i) {
                    case 0:
                    case 1:
                        Draw.fill(g, lx, y - 1.5F, 14.0F, 3.0F, color);
                        break;
                    case 2:
                        Draw.fill(g, lx + 1.0F, y - 5.0F, 12.0F, 10.0F, Theme.white(0.18F));
                        break;
                    default:
                        Draw.ring(g, this.ceilingIcon, 2.0F, 1.5F, color);
                }

                Draw.text(g, Fonts.Face.UI, this.legend[i], lx + 22.0F, y - 6.0F, 12.0F, -5656899);
            }

            if (!SurfacesScan.this.rangeText.equals(this.measured)) {
                this.measured = SurfacesScan.this.rangeText;
                this.rangeW = Draw.width(Fonts.Face.BOLD, SurfacesScan.this.rangeText, 16.0F);
            }

            Draw.text(g, Fonts.Face.UI, this.rangeCaption, this.captionX, this.bounds.bottom() - 16.0F - 36.0F, 12.0F, -5656899);
            Draw.text(
                g, Fonts.Face.BOLD, SurfacesScan.this.rangeText, this.bounds.right() - 16.0F - this.rangeW, this.bounds.bottom() - 16.0F - 18.0F, 16.0F, -19569
            );
        }

        private void drawShape(GuiGraphics g, float k, int i, float ax, float az, float bx, float bz, boolean inUse) {
            float cx = this.sq.centerX();
            float cy = this.sq.centerY();
            float l = cx + ax * k;
            float r = cx + bx * k;
            float t = cy + az * k;
            float b = cy + bz * k;
            if (SurfacesScan.this.kind[i] == 0) {
                if (r - l < 1.0F) {
                    l -= 1.5F;
                    r = l + 3.0F;
                } else {
                    t -= 1.5F;
                    b = t + 3.0F;
                }
            }

            l = Math.max(l, this.sq.x() + 2.0F);
            t = Math.max(t, this.sq.y() + 2.0F);
            r = Math.min(r, this.sq.right() - 2.0F);
            b = Math.min(b, this.sq.bottom() - 2.0F);
            if (!(r <= l) && !(b <= t)) {
                int color = inUse ? -34235 : SurfacesScan.OTHER;
                switch (SurfacesScan.this.kind[i]) {
                    case 0:
                        Draw.fill(g, l, t, r - l, b - t, color);
                        break;
                    case 1:
                        Draw.fill(g, l, t, r - l, b - t, inUse ? Theme.alpha(-34235, 0.35F) : Theme.white(0.14F));
                        if (inUse) {
                            outline(g, l, t, r, b, -34235);
                        }
                        break;
                    default:
                        outline(g, l, t, r, b, color);
                }
            }
        }

        private static void outline(GuiGraphics g, float l, float t, float r, float b, int color) {
            float k = Math.min(1.5F, Math.min(r - l, b - t) / 2.0F);
            Draw.fill(g, l, t, r - l, k, color);
            Draw.fill(g, l, b - k, r - l, k, color);
            Draw.fill(g, l, t + k, k, b - t - 2.0F * k, color);
            Draw.fill(g, r - k, t + k, k, b - t - 2.0F * k, color);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class PlayerArrow {
        private static final int DIRECTIONS = 64;
        private static final float STEP = 0.5F;
        private static final float[] SHAPE = new float[]{0.0F, -11.0F, 7.0F, 9.0F, 0.0F, 3.0F, -7.0F, 9.0F};
        private static final float[][] SPANS = new float[64][];

        static void draw(GuiGraphics g, float cx, float cy, float yawDeg) {
            int d = Math.floorMod(Math.round((yawDeg + 180.0F) / 360.0F * 64.0F), 64);
            float[] spans = SPANS[d];
            if (spans == null) {
                spans = SPANS[d] = cut((Math.PI * 2) * d / 64.0);
            }

            for (int i = 0; i < spans.length; i += 3) {
                Draw.fill(g, cx + spans[i + 1], cy + spans[i], spans[i + 2] - spans[i + 1], 0.5F, -1);
            }
        }

        private static float[] cut(double a) {
            float cos = (float)Math.cos(a);
            float sin = (float)Math.sin(a);
            int n = SHAPE.length / 2;
            float[] xs = new float[n];
            float[] ys = new float[n];
            float top = Float.MAX_VALUE;
            float bottom = -Float.MAX_VALUE;

            for (int i = 0; i < n; i++) {
                float x = SHAPE[2 * i];
                float y = SHAPE[2 * i + 1];
                xs[i] = x * cos - y * sin;
                ys[i] = x * sin + y * cos;
                top = Math.min(top, ys[i]);
                bottom = Math.max(bottom, ys[i]);
            }

            float[] out = new float[6 * (int)Math.ceil((bottom - top) / 0.5F + 1.0F)];
            int len = 0;
            float[] hits = new float[n];

            for (float y = (float)Math.floor(top / 0.5F) * 0.5F; y < bottom; y += 0.5F) {
                float yc = y + 0.25F;
                int h = 0;

                for (int i = 0; i < n; i++) {
                    int j = (i + 1) % n;
                    if (ys[i] <= yc != ys[j] <= yc) {
                        hits[h++] = xs[i] + (yc - ys[i]) / (ys[j] - ys[i]) * (xs[j] - xs[i]);
                    }
                }

                Arrays.sort(hits, 0, h);

                for (int k = 0; k + 1 < h; k += 2) {
                    out[len++] = y;
                    out[len++] = hits[k];
                    out[len++] = hits[k + 1];
                }
            }

            return Arrays.copyOf(out, len);
        }
    }

    @Environment(EnvType.CLIENT)
    private final class Tile extends Widget {
        private static final float PAD = 14.0F;
        private final int which;
        private final String caption;
        private String shown;
        private float size = 18.0F;

        Tile(Rect bounds, int which) {
            super(bounds);
            this.which = which;
            this.caption = I18n.get(new String[]{"lyrica.surfaces.found", "lyrica.surfaces.writing", "lyrica.surfaces.textColor"}[which]);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            SurfacesScan.this.refresh(nowMs);
            String v = SurfacesScan.this.values[this.which];
            if (!v.equals(this.shown)) {
                this.shown = v;
                float room = this.bounds.w() - 28.0F;
                this.size = 18.0F;

                while (this.size > 12.0F && Draw.width(Fonts.Face.BOLD, v, this.size) > room) {
                    this.size -= 0.5F;
                }
            }

            Draw.rounded(g, this.bounds, 12.0F, -15394521);
            Draw.text(g, Fonts.Face.UI, this.caption, this.bounds.x() + 14.0F, this.bounds.y() + 12.0F, 12.0F, -5656899);
            Draw.text(
                g, Fonts.Face.BOLD, this.shown, this.bounds.x() + 14.0F, this.bounds.bottom() - 12.0F - 18.0F + (18.0F - this.size) / 2.0F, this.size, -789256
            );
        }
    }
}
