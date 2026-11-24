package io.github.m4ssivee.lyrica.core.scene;

import io.github.m4ssivee.lyrica.core.Easing;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StageLines {
    public static final long FADE_IN_MS = 250L;
    public static final long FADE_OUT_MS = 400L;
    public static final long MOVE_MS = 380L;
    public static final float OLD_SCALE = 0.86F;
    public static final float OLD_SCALE_MIN = 0.72F;
    public static final float OLD_FADE = 0.62F;
    public static final float OLD_MIN = 0.35F;
    private final List<StageLines.Line> lines = new ArrayList<>();
    private final List<StageLines.Line> view = Collections.unmodifiableList(this.lines);
    private Object source;
    private long leaveMs = 400L;

    public void leaveMs(long ms) {
        this.leaveMs = Math.max(1L, ms);
    }

    public void update(int index, long startMs, String text, long nowMs, int kept, StageLines.Placer placer) {
        this.update(index, startMs, text, nowMs, kept, placer, Double.POSITIVE_INFINITY);
    }

    public void update(int index, long startMs, String text, long nowMs, int kept, StageLines.Placer placer, double snapRadius) {
        boolean gap = text == null || text.isBlank();
        if (gap) {
            for (StageLines.Line l : this.lines) {
                kill(l, nowMs);
            }
        } else {
            StageLines.Line newest = this.lines.isEmpty() ? null : this.lines.get(0);
            if (newest != null && startMs < newest.startMs) {
                this.lines.clear();
                newest = null;
            }

            boolean same = newest != null && !newest.dying() && newest.index == index && newest.startMs == startMs && newest.text.equals(text);
            if (!same) {
                StageSpot.Spot spot = placer.place();
                boolean near = newest != null && distance(spot, newest.spot) <= snapRadius;
                if (near) {
                    spot = newest.spot;
                }

                for (StageLines.Line l : this.lines) {
                    l.age++;
                    l.agedMs = nowMs;
                    if (!near || l.spot != spot) {
                        kill(l, nowMs);
                    }
                }

                this.lines.add(0, new StageLines.Line(index, startMs, text, nowMs, spot));
            }
        }

        for (StageLines.Line l : this.lines) {
            if (l.age > Math.max(0, kept)) {
                kill(l, nowMs);
            }
        }

        for (int i = this.lines.size() - 1; i >= 0; i--) {
            StageLines.Line l = this.lines.get(i);
            if (l.dying() && nowMs - l.dyingMs >= this.leaveMs) {
                this.lines.remove(i);
            }
        }
    }

    public void source(Object lyrics) {
        if (lyrics != this.source) {
            this.lines.clear();
            this.source = lyrics;
        }
    }

    public void dropIfFar(double x, double y, double z, double maxDistance) {
        if (!this.lines.isEmpty()) {
            StageSpot.Spot s = this.lines.get(0).spot;
            double dx = s.x() - x;
            double dy = s.y() - y;
            double dz = s.z() - z;
            if (dx * dx + dy * dy + dz * dz > maxDistance * maxDistance) {
                this.lines.clear();
            }
        }
    }

    private static double distance(StageSpot.Spot a, StageSpot.Spot b) {
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        double dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void kill(StageLines.Line l, long nowMs) {
        if (l.dyingMs < 0L) {
            l.dyingMs = nowMs;
        }
    }

    public void finish(StageLines.Line l) {
        if (l.dying()) {
            this.lines.remove(l);
        }
    }

    public List<StageLines.Line> lines() {
        return this.view;
    }

    public void clear() {
        this.lines.clear();
    }

    public float alpha(StageLines.Line l, long nowMs) {
        double out = l.dyingMs < 0L ? 1.0 : 1.0 - Easing.clamp01((double)(nowMs - l.dyingMs) / this.leaveMs);
        return (float)(this.alphaKept(l, nowMs) * out);
    }

    public float alphaKept(StageLines.Line l, long nowMs) {
        double in = Easing.clamp01((nowMs - l.bornMs) / 250.0);
        double aged = Easing.clamp01((nowMs - l.agedMs) / 380.0);
        double before = l.age == 0 ? 1.0 : Math.max(0.35F, Math.pow(0.62F, l.age - 1));
        double now = Math.max(0.35F, Math.pow(0.62F, l.age));
        double age = Easing.lerp(before, now, Easing.easeInOutCubic(aged));
        return (float)(Easing.easeOutCubic(in) * age);
    }

    public float scaleKept(StageLines.Line l, long nowMs) {
        double aged = Easing.clamp01((nowMs - l.agedMs) / 380.0);
        double before = l.age == 0 ? 1.0 : Math.max(0.72F, Math.pow(0.86F, l.age - 1));
        double now = Math.max(0.72F, Math.pow(0.86F, l.age));
        return (float)Easing.lerp(before, now, Easing.easeInOutCubic(aged));
    }

    public float moveProgress(long nowMs) {
        return this.lines.isEmpty() ? 1.0F : (float)Easing.easeInOutCubic(Easing.clamp01((nowMs - this.lines.get(0).bornMs) / 380.0));
    }

    public static final class Line {
        private final int index;
        private final long startMs;
        private final String text;
        private final long bornMs;
        private final StageSpot.Spot spot;
        private int age;
        private long agedMs;
        private long dyingMs = -1L;
        public Object cache;

        Line(int index, long startMs, String text, long bornMs, StageSpot.Spot spot) {
            this.index = index;
            this.startMs = startMs;
            this.text = text;
            this.bornMs = bornMs;
            this.spot = spot;
            this.agedMs = bornMs;
        }

        public String text() {
            return this.text;
        }

        public StageSpot.Spot spot() {
            return this.spot;
        }

        public int age() {
            return this.age;
        }

        public boolean dying() {
            return this.dyingMs >= 0L;
        }

        public long bornMs() {
            return this.bornMs;
        }

        public long startMs() {
            return this.startMs;
        }
    }

    @FunctionalInterface
    public interface Placer {
        StageSpot.Spot place();
    }
}
