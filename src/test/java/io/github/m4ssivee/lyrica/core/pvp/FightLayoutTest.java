package io.github.m4ssivee.lyrica.core.pvp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FightLayoutTest {
    private static float[] words(int n, float w) {
        float[] out = new float[n];
        Arrays.fill(out, w);
        return out;
    }

    @Test
    void aShortLineKeepsItsSize() {
        FightLayout.Layout l = FightLayout.of(words(4, 20.0F), 3.0F, 460.0F);
        assertEquals(FightLayout.BASE, l.size(), 1e-6);
        assertArrayEquals(new int[] {0}, l.rowStarts());
    }

    @Test
    void aLongLineShrinksToFit() {
        // 10 words of 50 + spaces = 527 at size 9, room 460
        FightLayout.Layout l = FightLayout.of(words(10, 50.0F), 3.0F, 460.0F);
        assertEquals(1, l.rowStarts().length);
        assertTrue(l.size() < FightLayout.BASE && l.size() >= FightLayout.MIN);
        assertTrue(527.0F * l.size() / FightLayout.BASE <= 460.0F + 1e-3);
    }

    @Test
    void aVeryLongLineWrapsInTwoRowsThatFit() {
        FightLayout.Layout l = FightLayout.of(words(20, 50.0F), 3.0F, 460.0F);
        assertEquals(2, l.rowStarts().length);
        assertEquals(10, l.rowStarts()[1]);
        float row = (10 * 50.0F + 9 * 3.0F) * l.size() / FightLayout.BASE;
        assertTrue(row <= 460.0F + 1e-3, "row " + row);
        assertTrue(l.size() >= FightLayout.MIN);
    }

    @Test
    void sitsAboveTheHeldItemName() {
        // vanilla draws the held item name at h - 59 and the action bar at h - 68
        assertTrue(FightLayout.bottomY(480) <= 480 - 68 - 2);
    }
}
