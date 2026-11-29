package io.github.m4ssivee.lyrica.core.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KineticFitTest {
    @Test
    void aLongStretchedWordKeepsMostOfItsSize() {
        // normal width 1.2 blocks, fully stretched 5x = 6 blocks, 6x3 box, no tilt
        float old = KineticTimeline.fitScale(1.0F, 2.0F * KineticTimeline.extent(6.0F, 0.5F, 0.0F)[0], 2.0F, 6.0F, 3.0F);
        float now = KineticTimeline.stretchFitScale(1.0F, 1.2F, 6.0F, 0.5F, 0.0F, 6.0F, 3.0F);
        assertTrue(old < 0.75F);
        assertEquals(1.0F, now, 1e-4, "the stretched word may use the full box width");
    }

    @Test
    void theStretchedWordStillFitsTheBox() {
        float s = KineticTimeline.stretchFitScale(1.0F, 2.0F, 12.0F, 0.5F, 0.0F, 6.0F, 3.0F);
        assertEquals(0.5F, s, 1e-4);
    }

    @Test
    void theUnstretchedWordKeepsItsPopRoom() {
        float s = KineticTimeline.stretchFitScale(1.0F, 5.0F, 5.0F, 0.5F, 0.0F, 6.0F, 3.0F);
        assertEquals(KineticTimeline.fitScale(1.0F, 2.0F * KineticTimeline.extent(5.0F, 0.5F, 0.0F)[0], 6.0F), s, 1e-4);
    }
}
