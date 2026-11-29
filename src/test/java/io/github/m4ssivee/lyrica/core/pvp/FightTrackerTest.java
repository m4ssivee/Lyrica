package io.github.m4ssivee.lyrica.core.pvp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FightTrackerTest {
    @Test
    void switchingToKeyOnlyEndsAnAutomaticFight() {
        FightTracker t = new FightTracker();
        t.tick(0L, true, 1.0F, false, FightTracker.ALL, PvpMode.AUTOMATIC, 8);
        assertTrue(t.inFight());
        t.tick(50L, true, 1.0F, false, FightTracker.ALL, PvpMode.KEY_ONLY, 8);
        assertFalse(t.inFight());
    }

    @Test
    void keyOnlyStillFollowsTheKey() {
        FightTracker t = new FightTracker();
        t.tick(0L, false, 1.0F, false, FightTracker.ALL, PvpMode.KEY_ONLY, 8);
        t.keyToggle(10L);
        t.tick(50L, true, 1.0F, false, FightTracker.ALL, PvpMode.KEY_ONLY, 8);
        assertTrue(t.inFight());
        t.keyToggle(60L);
        t.tick(100L, true, 1.0F, false, FightTracker.ALL, PvpMode.KEY_ONLY, 8);
        assertFalse(t.inFight());
    }
}
