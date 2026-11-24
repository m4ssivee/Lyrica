package io.github.m4ssivee.lyrica.core.clip;

import io.github.m4ssivee.lyrica.core.ui.Rect;

public enum FrameGuide {
    OFF(0, 0),
    R9_16(9, 16),
    R1_1(1, 1),
    R16_9(16, 9);

    private static final double CAPTION = 0.18;
    private final int rw;
    private final int rh;

    FrameGuide(int rw, int rh) {
        this.rw = rw;
        this.rh = rh;
    }

    public Rect rect(int screenW, int screenH) {
        if (screenW > 0 && screenH > 0) {
            long screenCross = (long)screenW * this.rh;
            long guideCross = (long)screenH * this.rw;
            if (this.rw != 0 && screenCross != guideCross) {
                int w;
                int h;
                if (screenCross > guideCross) {
                    h = screenH;
                    w = (int)Math.round((double)screenH * this.rw / this.rh);
                } else {
                    w = screenW;
                    h = (int)Math.round((double)screenW * this.rh / this.rw);
                }

                return new Rect(Math.round((screenW - w) / 2.0F), Math.round((screenH - h) / 2.0F), w, h);
            } else {
                return new Rect(0.0F, 0.0F, screenW, screenH);
            }
        } else {
            return new Rect(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    public Rect safe(int screenW, int screenH) {
        Rect r = this.rect(screenW, screenH);
        return new Rect(r.x(), r.y(), r.w(), r.h() - (float)Math.round(r.h() * 0.18));
    }
}
