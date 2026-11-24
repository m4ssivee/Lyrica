package io.github.m4ssivee.lyrica.core.motion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StretchTest {
    private static final String[] WORDS = {"I", "love", "you", "so", "much"};
    private static final long[] START = {0, 300, 1800, 2100, 2400};
    private static final long[] END = {300, 1800, 2100, 2400, 2700};

    @Test
    void lineTimedNeverStretches() {
        assertArrayEquals(new int[5], Stretch.plan(WORDS, START, END, false));
    }

    @Test
    void heldWordAmongRealWordsStretches() {
        int[] plan = Stretch.plan(WORDS, START, END, true);
        // "love" is held 1500 ms against a 300 ms median: round(1200 / 180) = 7
        assertArrayEquals(new int[] {0, 7, 0, 0, 0}, plan);
    }

    @Test
    void fewerThanTwoOtherRealWordsMeansNoStretch() {
        boolean[] real = {false, true, true, false, false};
        assertArrayEquals(new int[5], Stretch.plan(WORDS, START, END, true, real));
    }

    @Test
    void stretchedText() {
        assertEquals("loooove", Stretch.text("love", 3));
        assertEquals("babyyy", Stretch.text("baby", 2));
        assertEquals("geceee", Stretch.text("gece", 2, true));
        assertEquals("aaaşk", Stretch.text("aşk", 2));
        assertEquals("yeaaah", Stretch.text("yeah", 2));
        assertEquals("eye", Stretch.text("eye", 3));
    }
}
