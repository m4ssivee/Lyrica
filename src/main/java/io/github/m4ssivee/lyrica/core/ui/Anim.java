package io.github.m4ssivee.lyrica.core.ui;

public final class Anim {
    private static final float TIME_CONSTANT_MS = 160.0F;
    private static final float EPSILON = 0.001F;
    private float value;
    private float target;
    private long lastMs = Long.MIN_VALUE;

    public Anim(float value) {
        this.value = value;
        this.target = value;
    }

    public void target(float t) {
        this.target = t;
    }

    public void snap(float v) {
        this.value = v;
        this.target = v;
    }

    public float get(long nowMs) {
        if (this.lastMs != Long.MIN_VALUE && nowMs > this.lastMs && this.value != this.target) {
            float k = 1.0F - (float)Math.exp((float)(-(nowMs - this.lastMs)) / 160.0F);
            this.value = this.value + (this.target - this.value) * k;
            if (Math.abs(this.target - this.value) < 0.001F) {
                this.value = this.target;
            }
        }

        this.lastMs = nowMs;
        return this.value;
    }
}
