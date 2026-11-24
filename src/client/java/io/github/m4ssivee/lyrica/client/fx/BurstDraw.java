package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.core.fx.Burst;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class BurstDraw {
    private static final float PEAK = 0.85F;
    private static final float MIN_PX = 4.0F;
    private static final float MAX_PX = 10.0F;
    private static final float LIFE_MS = 700.0F;

    private BurstDraw() {
    }

    static void world(IconDraw d, LineBox b, Burst.Spark[] sparks, long msSinceLineStart, float level, int rgb, float guiScale) {
        if (!(level <= 0.0F) && msSinceLineStart >= 0L && !((float)msSinceLineStart >= 700.0F) && !(b.pxPerUnit <= 0.0F)) {
            float cx = b.x + b.w / 2.0F;
            float cy = b.y + b.h / 2.0F;
            float drift = 1.0F + 0.35F * (float)msSinceLineStart / 700.0F;

            for (Burst.Spark s : sparks) {
                float a = Burst.alpha(msSinceLineStart, s) * level * 0.85F * b.alpha;
                if (!(a <= 0.004F)) {
                    double ang = Math.toRadians(s.angleDeg());
                    float out = s.distance() * b.h * 0.45F * drift;
                    float x = cx + (float)Math.cos(ang) * (b.w / 2.0F + out);
                    float y = cy - (float)Math.sin(ang) * (b.h / 2.0F + out);
                    float px = 4.0F + 6.0F * Math.clamp((s.size() - 0.12F) / 0.12F, 0.0F, 1.0F);
                    float size = px * guiScale / b.pxPerUnit;
                    d.world(b.plane, b.depthTested, IconDraw.spark(px * guiScale), x, y, size, size, 0.0F, IconDraw.argb(rgb, a));
                }
            }
        }
    }
}
