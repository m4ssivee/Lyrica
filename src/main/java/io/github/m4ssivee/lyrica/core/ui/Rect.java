package io.github.m4ssivee.lyrica.core.ui;

public record Rect(float x, float y, float w, float h) {
    public float right() {
        return this.x + this.w;
    }

    public float bottom() {
        return this.y + this.h;
    }

    public float centerX() {
        return this.x + this.w / 2.0F;
    }

    public float centerY() {
        return this.y + this.h / 2.0F;
    }

    public boolean contains(double px, double py) {
        return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
    }

    public Rect inset(float d) {
        return new Rect(this.x + d, this.y + d, Math.max(0.0F, this.w - 2.0F * d), Math.max(0.0F, this.h - 2.0F * d));
    }

    public Rect[] columns(int n, float gap) {
        Rect[] out = new Rect[n];
        float cw = (this.w - gap * (n - 1)) / n;

        for (int i = 0; i < n; i++) {
            out[i] = new Rect(this.x + i * (cw + gap), this.y, cw, this.h);
        }

        return out;
    }

    public Rect[] rows(int n, float gap) {
        Rect[] out = new Rect[n];
        float rh = (this.h - gap * (n - 1)) / n;

        for (int i = 0; i < n; i++) {
            out[i] = new Rect(this.x, this.y + i * (rh + gap), this.w, rh);
        }

        return out;
    }
}
