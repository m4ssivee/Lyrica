package io.github.m4ssivee.lyrica.client.pvp;

import io.github.m4ssivee.lyrica.core.pvp.ClearSpace;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class FightDraw {
    public static float alpha = 1.0F;
    public static boolean clear;
    private static int cx;
    private static int cy;
    private static int r;
    private static final Quaternionf VIEW = new Quaternionf();
    private static float focal;
    private static float guiScale;
    private static final Vector3f P = new Vector3f();
    private static final Vector2f Q = new Vector2f();

    private FightDraw() {
    }

    public static void begin(float a, int level, int guiW, int guiH) {
        alpha = a;
        r = ClearSpace.radius(level, guiH);
        clear = r > 0;
        cx = guiW / 2;
        cy = guiH / 2;
    }

    public static void camera(Quaternionf orientation, float pxPerBlockAtOne, float scale) {
        orientation.conjugate(VIEW);
        focal = pxPerBlockAtOne;
        guiScale = scale;
    }

    public static void end() {
        alpha = 1.0F;
        clear = false;
    }

    public static int fade(int argb) {
        if (alpha >= 1.0F) {
            return argb;
        }

        int a = Math.round((argb >>> 24) * alpha);
        return a << 24 | argb & 16777215;
    }

    public static boolean hitsGui(Matrix3x2f m, float x, float y, float w, float h) {
        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;

        for (int i = 0; i < 4; i++) {
            m.transformPosition((i & 1) == 0 ? x : x + w, (i & 2) == 0 ? y : y + h, Q);
            x0 = Math.min(x0, Q.x);
            y0 = Math.min(y0, Q.y);
            x1 = Math.max(x1, Q.x);
            y1 = Math.max(y1, Q.y);
        }

        return ClearSpace.hits(cx, cy, r, x0, y0, x1 - x0, y1 - y0);
    }

    public static boolean hitsWorld(Matrix4f m, float x, float y, float w, float h) {
        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;

        for (int i = 0; i < 4; i++) {
            m.transformPosition((i & 1) == 0 ? x : x + w, (i & 2) == 0 ? y : y + h, 0.0F, P);
            VIEW.transform(P);
            float depth = -P.z;
            if (depth < 0.05F) {
                return true;
            }

            float sx = cx + P.x / depth * focal / guiScale;
            float sy = cy - P.y / depth * focal / guiScale;
            x0 = Math.min(x0, sx);
            y0 = Math.min(y0, sy);
            x1 = Math.max(x1, sx);
            y1 = Math.max(y1, sy);
        }

        return ClearSpace.hits(cx, cy, r, x0, y0, x1 - x0, y1 - y0);
    }
}
