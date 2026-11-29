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

    @Test
    void newClipHideOptionsStartOnForOldSettings(@TempDir Path dir) throws Exception {
        // saved before scoreboard / effects / boss bar / subtitles / titles existed; chat (4) was off
        Files.writeString(dir.resolve("settings.json"), "{\"clipHide\": 51}");
        Settings s = new SettingsStore(dir).load();
        assertEquals(51 | Settings.CLIP_HIDE_NEW, s.clipHide);
        // turning one of them off sticks
        s.clipHide &= ~64;
        s.clamp();
        assertEquals(0, s.clipHide & 64);
    }

    @Test
    void freshSettingsHideEverythingNewWhileRecording() {
        Settings s = new Settings();
        s.clamp();
        assertEquals(Settings.CLIP_HIDE_NEW, s.clipHide & Settings.CLIP_HIDE_NEW);
    }

    @Test
    void customScenesWithAnUnknownKindAreKeptAsStage(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("settings.json"),
            "{\"custom\": [{\"id\": \"mine\", \"name\": \"Mine\", \"kind\": \"HOLOGRAM\", \"look\": {}}]}");
        Settings s = new SettingsStore(dir).load();
        assertEquals(1, s.custom.size());
        assertEquals(SceneKind.STAGE, s.custom.get(0).kind());
    }
}
