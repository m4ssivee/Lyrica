package io.github.m4ssivee.lyrica.client.fx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class FrameMeter {
    private static final long WINDOW_NS = 1000000000L;
    private static final long GAP_NS = 500000000L;
    private long lastNs;
    private long sumNs;
    private int frames;
    private float avgMs = 16.0F;

    public void frame(long nowNs) {
        if (this.lastNs == 0L) {
            this.lastNs = nowNs;
        } else {
            long dt = Math.clamp(nowNs - this.lastNs, 0L, 500000000L);
            this.lastNs = nowNs;
            this.sumNs += dt;
            this.frames++;
            if (this.sumNs >= 1000000000L) {
                this.avgMs = (float)this.sumNs / 1000000.0F / this.frames;
                this.sumNs = 0L;
                this.frames = 0;
            }
        }
    }

    public float avgMs() {
        return this.avgMs;
    }
}
