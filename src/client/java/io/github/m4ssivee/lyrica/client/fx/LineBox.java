package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class LineBox {
    public final Matrix4f plane = new Matrix4f();
    public boolean hud;
    public boolean depthTested;
    public float x;
    public float y;
    public float w;
    public float h;
    public float wideX;
    public float wideW;
    public int word = -1;
    public boolean avoid;
    public float avoidX;
    public float avoidY;
    public float avoidW;
    public float avoidH;
    public long posMs;
    public float cap;
    public float pxPerUnit;
    public float alpha;
    public long startMs;
    public String text;
    public boolean current;
    public Object stack;
    public float lift;
    public LyricText.Layout layout;
    public float layoutTop;
    public boolean clipped;
    public float clipX0;
    public float clipY0;
    public float clipX1;
    public float clipY1;
    public int tint = -1;

    void copy(LineBox o) {
        this.plane.set(o.plane);
        this.hud = o.hud;
        this.depthTested = o.depthTested;
        this.x = o.x;
        this.y = o.y;
        this.w = o.w;
        this.wideX = o.wideX;
        this.wideW = o.wideW;
        this.word = o.word;
        this.avoid = o.avoid;
        this.avoidX = o.avoidX;
        this.avoidY = o.avoidY;
        this.avoidW = o.avoidW;
        this.avoidH = o.avoidH;
        this.posMs = o.posMs;
        this.h = o.h;
        this.cap = o.cap;
        this.pxPerUnit = o.pxPerUnit;
        this.alpha = o.alpha;
        this.startMs = o.startMs;
        this.text = o.text;
        this.current = o.current;
        this.stack = o.stack;
        this.lift = o.lift;
        this.layout = o.layout;
        this.layoutTop = o.layoutTop;
        this.clipped = o.clipped;
        this.clipX0 = o.clipX0;
        this.clipY0 = o.clipY0;
        this.clipX1 = o.clipX1;
        this.clipY1 = o.clipY1;
        this.tint = o.tint;
    }

    @Environment(EnvType.CLIENT)
    public static final class Set {
        private static final int MAX = 12;
        private final LineBox[] boxes = new LineBox[12];
        private int size;

        public void clear() {
            this.size = 0;
        }

        public LineBox add() {
            if (this.size >= 12) {
                return null;
            }

            LineBox b = this.boxes[this.size];
            if (b == null) {
                b = this.boxes[this.size] = new LineBox();
            }

            this.size++;
            b.hud = b.depthTested = b.current = b.clipped = b.avoid = false;
            b.wideW = 0.0F;
            b.x = b.y = b.w = b.h = b.wideX = 0.0F;
            b.word = -1;
            b.stack = null;
            b.lift = 0.0F;
            b.layout = null;
            b.tint = -1;
            b.alpha = 1.0F;
            b.text = "";
            return b;
        }

        public void addAll(LineBox.Set o) {
            for (int i = 0; i < o.size; i++) {
                LineBox b = this.add();
                if (b != null) {
                    b.copy(o.boxes[i]);
                }
            }
        }

        public int size() {
            return this.size;
        }

        public LineBox get(int i) {
            return this.boxes[i];
        }
    }
}
