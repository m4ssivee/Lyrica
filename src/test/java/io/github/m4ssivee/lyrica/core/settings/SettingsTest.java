package io.github.m4ssivee.lyrica.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsTest {
    @Test
    void clampKeepsValuesInRange() {
        Settings s = new Settings();
        s.calmSeconds = 99;
        s.clearSpace = -4;
        s.pvpServers = new ArrayList<>(Arrays.asList(" Example.ORG ", "example.org", null, ""));
        s.playerSource = "  ";
        s.clamp();
        assertEquals(30, s.calmSeconds);
        assertEquals(0, s.clearSpace);
        assertEquals(List.of("example.org"), s.pvpServers);
        assertEquals("auto", s.playerSource);
    }

    @Test
    void missingFileGivesDefaults(@TempDir Path dir) {
        Settings s = new SettingsStore(dir).load();
        assertEquals("stage", s.activeScene);
        assertTrue(s.enabled);
    }

    @Test
    void brokenFileGivesDefaultsAndIsMovedAside(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("settings.json"), "{ not json");
        Settings s = new SettingsStore(dir).load();
        assertEquals("stage", s.activeScene);
        assertTrue(Files.exists(dir.resolve("settings.json.bad")));
    }

    @Test
    void loadClampsStoredValues(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("settings.json"), "{\"activeScene\": null, \"calmSeconds\": 1}");
        Settings s = new SettingsStore(dir).load();
        assertEquals("stage", s.activeScene);
        assertEquals(3, s.calmSeconds);
    }
}
