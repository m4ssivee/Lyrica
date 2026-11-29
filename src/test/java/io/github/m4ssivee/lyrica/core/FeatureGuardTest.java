package io.github.m4ssivee.lyrica.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FeatureGuardTest {
    @Test
    void theFirstFailureLogsOnceAndTurnsOnlyThatFeatureOff() {
        List<String> logged = new ArrayList<>();
        FeatureGuard g = new FeatureGuard((feature, error) -> logged.add(feature + ": " + error.getMessage()));
        int[] ran = {0, 0};
        g.run("stage.world", () -> { throw new IllegalStateException("boom"); });
        g.run("stage.world", () -> ran[0]++);
        g.run("stage.world", () -> { throw new IllegalStateException("again"); });
        g.run("minimal.hud", () -> ran[1]++);
        assertEquals(List.of("stage.world: boom"), logged);
        assertEquals(0, ran[0]);
        assertEquals(1, ran[1]);
        assertFalse(g.on("stage.world"));
        assertTrue(g.on("minimal.hud"));
    }

    @Test
    void linkageErrorsAreCaughtToo() {
        FeatureGuard g = new FeatureGuard((f, e) -> { });
        g.run("tick", () -> { throw new NoSuchMethodError("x"); });
        assertFalse(g.on("tick"));
    }

    @Test
    void aWorldJoinTurnsEverythingBackOn() {
        FeatureGuard g = new FeatureGuard((f, e) -> { });
        g.run("tick", () -> { throw new RuntimeException(); });
        g.reset();
        assertTrue(g.on("tick"));
        int[] ran = {0};
        g.run("tick", () -> ran[0]++);
        assertEquals(1, ran[0]);
    }
}
