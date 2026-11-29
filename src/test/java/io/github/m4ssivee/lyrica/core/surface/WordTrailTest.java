package io.github.m4ssivee.lyrica.core.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WordTrailTest {
    @Test
    void rowEndIsWhereTheRowFinishesOnceAllItsWordsAreIn() {
        // 10 blocks wide, k = 0.01 block/unit: words of 100 units = 1 block, space 0.1
        WordTrail.Run run = WordTrail.Run.start(10.5F, 4.0F, 0.01F, 650.0F, 1, 50.0F, 30.0F, 10.0F, 0.0F, 0.0F, 3);
        float[] slot = new float[2];
        assertTrue(run.next(100.0F, slot));
        float end = run.rowEnd(new float[] {100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F}, 0);
        // the block is 6.5 wide, centred: the row ends at +3.25 after 5 more words (6 in all fit 6.5)
        assertEquals(3.25F, end, 1e-3);
        // nothing was committed by the look-ahead
        assertEquals(0, run.row());
        assertTrue(run.next(100.0F, slot));
        assertEquals(-3.25F + 1.0F + 0.1F + 0.5F, slot[0], 1e-3);
    }

    @Test
    void shiftCentresWhatIsWrittenSoFarAndEndsAtZero() {
        assertEquals(2.0F, WordTrail.revealShift(5.0F, 1.0F), 1e-6);
        assertEquals(0.0F, WordTrail.revealShift(5.0F, 5.0F), 1e-6);
        assertEquals(0.0F, WordTrail.revealShift(5.0F, 6.0F), 1e-6);
    }
}
