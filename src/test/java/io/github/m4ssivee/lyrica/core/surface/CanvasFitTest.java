package io.github.m4ssivee.lyrica.core.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CanvasFitTest {
    private static final float CAP = 28.0F; // design units
    private static final float STEP = 50.0F;
    private static final float SPACE = 10.0F;

    private static float[] words(int n, float w) {
        float[] out = new float[n];
        Arrays.fill(out, w);
        return out;
    }

    @Test
    void aSmallWallTakesOnlyTheWordsItHoldsAtAReadableSize() {
        Canvas small = new Canvas(Side.NORTH, 0, 0, 0, 3, 2, 0xFF808080);
        float[] line = words(12, 120.0F);
        CanvasFit.Readable r = CanvasFit.fitReadable(small, line, SPACE, CAP, STEP, 100);
        assertNotNull(r);
        assertTrue(r.words() < line.length, "the overflow goes to the next canvas, took " + r.words());
        assertTrue(CAP * r.placed().blocksPerUnit() >= CanvasFit.readableCapital(100) - 1e-4,
            "capital " + CAP * r.placed().blocksPerUnit());
        // the old fit squeezed everything to a tiny size
        CanvasFit.Placed all = CanvasFit.fit(small, line, SPACE, CAP, STEP, 100);
        assertTrue(all == null || CAP * all.blocksPerUnit() < CanvasFit.readableCapital(100));
    }

    @Test
    void aBigWallStillTakesTheWholeLine() {
        Canvas big = new Canvas(Side.NORTH, 0, 0, 0, 14, 6, 0xFF808080);
        float[] line = words(6, 120.0F);
        CanvasFit.Readable r = CanvasFit.fitReadable(big, line, SPACE, CAP, STEP, 100);
        assertNotNull(r);
        assertEquals(line.length, r.words());
    }

    @Test
    void tooSmallForEvenOneReadableWordIsRefused() {
        Canvas tiny = new Canvas(Side.NORTH, 0, 0, 0, 1, 1, 0xFF808080);
        assertNull(CanvasFit.fitReadable(tiny, words(3, 400.0F), SPACE, CAP, STEP, 100));
    }

    @Test
    void readableCapitalFollowsTheSizeSetting() {
        assertEquals(0.36F, CanvasFit.readableCapital(100), 1e-4);
        assertEquals(0.72F, CanvasFit.readableCapital(200), 1e-4);
    }

    @Test
    void laterCanvasesMayGrowButStayClose() {
        assertEquals(0.5F, CanvasFit.nextSize(0.5F, -1.0F), 1e-6);
        assertEquals(0.3F, CanvasFit.nextSize(0.3F, 0.5F), 1e-6);
        assertEquals(0.75F, CanvasFit.nextSize(2.0F, 0.5F), 1e-6);
    }
}
