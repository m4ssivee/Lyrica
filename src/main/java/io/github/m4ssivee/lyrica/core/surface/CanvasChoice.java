package io.github.m4ssivee.lyrica.core.surface;

import java.util.List;

public final class CanvasChoice {
    private Canvas current;
    private int linesOnCurrent;

    public Canvas next(List<Canvas> scored, int[] scores, int stayLines, boolean currentStillValid) {
        if (this.stays(stayLines, currentStillValid)) {
            this.linesOnCurrent++;
            return this.current;
        }

        Canvas best = null;
        int bestScore = 0;
        int n = Math.min(scored.size(), scores.length);

        for (int i = 0; i < n; i++) {
            if (scores[i] > bestScore) {
                bestScore = scores[i];
                best = scored.get(i);
            }
        }

        this.current = best;
        this.linesOnCurrent = best == null ? 0 : 1;
        return best;
    }

    public boolean stays(int stayLines, boolean currentStillValid) {
        return this.current != null && currentStillValid && this.linesOnCurrent < Math.max(1, stayLines);
    }

    public void reset() {
        this.current = null;
        this.linesOnCurrent = 0;
    }
}
