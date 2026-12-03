package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.RenderCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.client.pvp.FightDraw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
final class WorldText implements LyricText.Sink {
    private static final int EDGE_ORDER = 0;
    private static final int LETTER_ORDER = 1;
    private OrderedSubmitNodeCollector edges;
    private OrderedSubmitNodeCollector letters;
    private OrderedSubmitNodeCollector target;
    PoseStack pose;
    float pxPerUnit;
    boolean depthTested;
    private static final float LETTER_LIFT_BLOCKS = 0.005F;
    private FormattedCharSequence seq;
    private float k;
    private float letterLift;
    private final Matrix3f basis = new Matrix3f();
    private final Quaternionf facing = new Quaternionf();
    private final Quaternionf turn = new Quaternionf();
    private final Quaternionf tilt = new Quaternionf();

    @Override
    public float width(Fonts.Face face, String s, float size) {
        return Fonts.unitWidth(face, s) * size / Fonts.emUnits(face);
    }

    @Override
    public void begin(Fonts.Face face, String s, float x, float y, float size) {
        float em = Fonts.emUnits(face);
        int tier = face.pixelFont() ? 0 : face.tier(size * this.pxPerUnit);
        this.k = size / em;
        float top = y + size / 2.0F + face.capHeight() * em * this.k / 2.0F - 7.0F * this.k;
        this.seq = s.isEmpty() ? null : Fonts.sequence(face, tier, s);
        this.pose.pushPose();
        this.pose.translate(x, top, 0.0F);
        this.pose.scale(this.k, this.k, 1.0F);
        this.target = this.edges;
    }

    @Override
    public void main(int argb) {
        this.target = this.letters;
        if (this.depthTested) {
            this.pose.translate(0.0F, 0.0F, this.letterLift);
        }

        this.copy(0.0F, 0.0F, argb);
    }

    void collector(SubmitNodeCollector out) {
        this.edges = out.order(0);
        this.letters = out.order(1);
    }

    @Override
    public void copy(float dx, float dy, int argb) {
        argb = FightDraw.fade(argb);
        if (this.seq != null && argb >>> 24 >= 4) {
            this.target
                .submitText(
                    this.pose,
                    dx / this.k,
                    dy / this.k,
                    this.seq,
                    false,
                    this.depthTested ? DisplayMode.POLYGON_OFFSET : DisplayMode.SEE_THROUGH,
                    15728880,
                    argb,
                    0,
                    0
                );
        }
    }

    @Override
    public void end() {
        this.pose.popPose();
    }

    @Override
    public boolean fewerCopies() {
        return true;
    }

    @Override
    public void push(float tx, float ty, float px, float py, float sx, float sy, float tiltDeg) {
        this.pose.pushPose();
        this.pose.translate(tx + px, ty + py, 0.0F);
        if (tiltDeg != 0.0F) {
            RenderCompat.rotate(this.pose, this.tilt.rotationZ((float)Math.toRadians(tiltDeg)));
        }

        this.pose.scale(sx, sy, 1.0F);
        this.pose.translate(-px, -py, 0.0F);
    }

    @Override
    public void pop() {
        this.pose.popPose();
    }

    void beginPlane(Quaternionf toWorld, float rx, float ry, float rz, float[] right, float[] up, float blocksPerUnit, boolean depthTested) {
        float nx = right[1] * up[2] - right[2] * up[1];
        float ny = right[2] * up[0] - right[0] * up[2];
        float nz = right[0] * up[1] - right[1] * up[0];
        this.basis.set(right[0], right[1], right[2], up[0], up[1], up[2], nx, ny, nz);
        this.facing.setFromNormalized(this.basis);
        this.depthTested = depthTested;
        this.letterLift = 0.005F / blocksPerUnit;
        this.pose.pushPose();
        this.pose.translate(rx, ry, rz);
        RenderCompat.rotate(this.pose, this.turn.set(toWorld).mul(this.facing));
        this.pose.scale(blocksPerUnit, -blocksPerUnit, blocksPerUnit);
    }

    void endPlane() {
        this.pose.popPose();
        this.depthTested = false;
    }
}
