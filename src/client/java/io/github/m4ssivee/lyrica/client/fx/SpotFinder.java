package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.core.fx.IconSpot;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SpotFinder {
    private static final float BIG = 100000.0F;
    private final float[][] pool = new float[16][4];
    private final float[][] others = new float[16][];

    IconSpot.Spot place(LineFx fx, LineBox b, LineBox.Set boxes, Look look) {
        int n = 0;

        for (int i = 0; i < boxes.size(); i++) {
            LineBox o = boxes.get(i);
            if (o != b && o.stack != null && o.stack == b.stack && o.hud == b.hud && width(o) > 0.0F) {
                float top = o.y - (o.lift - b.lift);
                n = this.box(n, left(o), -(top + o.h), width(o), o.h);
            }
        }

        if (b.avoid) {
            n = this.box(n, b.avoidX, -(b.avoidY + b.avoidH), b.avoidW, b.avoidH);
        }

        if (b.clipped) {
            n = this.box(n, b.clipX0 - 100000.0F, -100000.0F, 100000.0F, 200000.0F);
            n = this.box(n, b.clipX1, -100000.0F, 100000.0F, 200000.0F);
            n = this.box(n, -100000.0F, -b.clipY0, 200000.0F, 100000.0F);
            n = this.box(n, -100000.0F, -b.clipY1 - 100000.0F, 200000.0F, 100000.0F);
        }

        for (int i = n; i < this.others.length; i++) {
            this.others[i] = null;
        }

        return IconSpot.place(look.iconPlace, left(b), -(b.y + b.h), width(b), b.h, b.cap, this.others, fx.seed);
    }

    static float followDx(LineBox b, IconSpot.Spot s) {
        return b.wideW > 0.0F ? IconSpot.follow(s.x(), b.wideX, b.wideW, b.x, b.w) : 0.0F;
    }

    private static float left(LineBox b) {
        return b.wideW > 0.0F ? b.wideX : b.x;
    }

    private static float width(LineBox b) {
        return b.wideW > 0.0F ? b.wideW : b.w;
    }

    private int box(int n, float x, float y, float w, float h) {
        if (n >= this.pool.length) {
            return n;
        }

        float[] r = this.pool[n];
        r[0] = x;
        r[1] = y;
        r[2] = w;
        r[3] = h;
        this.others[n] = r;
        return n + 1;
    }
}
