package io.github.m4ssivee.lyrica.core.fx;

public final class IntensityGate {
    private int step;

    public int step(float avgFrameMs) {
        float ms = !Float.isNaN(avgFrameMs) && !(avgFrameMs <= 0.0F) ? avgFrameMs : 16.0F;
        if (this.step == 0 && ms > 25.0F) {
            this.step = 1;
        }

        if (this.step == 1 && ms > 40.0F) {
            this.step = 2;
        }

        if (this.step == 2 && ms < 35.0F) {
            this.step = 1;
        }

        if (this.step == 1 && ms < 22.0F) {
            this.step = 0;
        }

        return this.step;
    }
}
