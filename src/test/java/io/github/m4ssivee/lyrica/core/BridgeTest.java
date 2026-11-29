package io.github.m4ssivee.lyrica.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class BridgeTest {
    private static final String TURKISH = "Gökyüzü Şarkısı: ğüşıöç İĞÜŞÖÇ";

    @Test
    void aTurkishTitleSurvivesTheBridgePipe() throws IOException {
        // what PowerShell (OutputEncoding UTF-8) or the macOS script writes, byte for byte
        String json = "{\"status\":\"Playing\",\"title\":\"" + TURKISH + "\",\"artist\":\"Barış Manço\",\"posMs\":1000}";
        byte[] bytes = (json + "\r\n").getBytes(StandardCharsets.UTF_8);
        try (BufferedReader in = MediaBridge.reader(new ByteArrayInputStream(bytes))) {
            NowPlaying np = BridgeParser.parse(in.readLine());
            assertNotNull(np);
            assertEquals(TURKISH, np.title());
            assertEquals("Barış Manço", np.artist());
        }
    }

    @Test
    void aTurkishTitleWrittenAsJsonEscapesAlsoParses() {
        // ConvertTo-Json in PowerShell 5.1 may escape non-ASCII as \\uXXXX
        String json = "{\"status\":\"Playing\",\"title\":\"G\\u00f6ky\\u00fcz\\u00fc \\u015earks\\u0131 \\u0130\"}";
        assertEquals("Gökyüzü Şarksı İ", BridgeParser.parse(json).title());
    }

    @Test
    void linesAreSortedByKind() {
        assertEquals(BridgeParser.Kind.SESSIONS, BridgeParser.kind("{\"sessions\":[]}"));
        assertEquals(BridgeParser.Kind.TRACK, BridgeParser.kind("{\"status\":\"Playing\",\"title\":\"x\"}"));
        assertEquals(BridgeParser.Kind.NONE, BridgeParser.kind("{\"status\":\"None\",\"problems\":\"Safari: no permission\"}"));
        assertEquals(BridgeParser.Kind.ERROR, BridgeParser.kind("{\"status\":\"Error\",\"message\":\"timeout\"}"));
        assertEquals(BridgeParser.Kind.OTHER, BridgeParser.kind("garbage"));
        assertEquals(BridgeParser.Kind.OTHER, BridgeParser.kind("{\"status\":"));
    }

    @Test
    void oddJsonDoesNotThrow() {
        assertNull(BridgeParser.parse("{\"status\":{\"a\":1}}"));
        NowPlaying np = BridgeParser.parse("{\"status\":\"Playing\",\"title\":[1,2],\"artist\":{\"x\":1},\"posMs\":\"abc\"}");
        assertNotNull(np);
        assertEquals("", np.title());
        assertEquals(0L, np.posMs());
        assertEquals(List.of(), BridgeParser.parseSessions("{\"sessions\":[{\"app\":{\"x\":1}}]}"));
    }

    @Test
    void problemsAreShownInTheDiagnostic() {
        assertEquals("None (Safari: no permission)", BridgeParser.describe("{\"status\":\"None\",\"problems\":\"Safari: no permission\"}"));
    }

    @Test
    void errorLinesClearTheTrackAfterThreeSeconds() {
        BridgeHealth h = new BridgeHealth();
        h.line(BridgeParser.Kind.TRACK, 0L);
        h.line(BridgeParser.Kind.ERROR, 1000L);
        assertFalse(h.clearTrack(3900L));
        h.line(BridgeParser.Kind.ERROR, 3000L);
        assertTrue(h.clearTrack(4000L));
        h.line(BridgeParser.Kind.TRACK, 4100L);
        assertFalse(h.clearTrack(4200L));
        // sessions lines do not end an error streak
        h.line(BridgeParser.Kind.ERROR, 5000L);
        h.line(BridgeParser.Kind.SESSIONS, 7000L);
        assertTrue(h.clearTrack(8000L));
    }

    @Test
    void silenceClearsTheTrackAfterFiveSecondsAndRestartsAfterTen() {
        BridgeHealth h = new BridgeHealth();
        h.started(0L);
        assertFalse(h.clearTrack(4000L));
        assertTrue(h.clearTrack(5100L));
        assertFalse(h.restartDue(9000L));
        assertTrue(h.restartDue(10_100L));
        h.line(BridgeParser.Kind.SESSIONS, 10_200L);
        assertFalse(h.restartDue(12_000L));
        assertFalse(h.clearTrack(12_000L));
    }

    @Test
    void aDeadReaderRestartsThreeTimesWithBackoff() {
        RestartBackoff b = new RestartBackoff();
        assertEquals(1000L, b.next(0L));
        assertEquals(2000L, b.next(5_000L));
        assertEquals(4000L, b.next(10_000L));
        assertEquals(-1L, b.next(20_000L));
        assertEquals(-1L, b.next(30_000L));
    }

    @Test
    void backoffForgetsOldDeaths() {
        RestartBackoff b = new RestartBackoff();
        b.next(0L);
        b.next(1_000L);
        b.next(2_000L);
        assertEquals(1000L, b.next(2_000L + RestartBackoff.FORGET_MS + 1L));
    }

    @Test
    void twoGameInstancesUseTheirOwnFiles() {
        Path dir = Path.of("bridge");
        MediaBridge.Paths a = MediaBridge.Paths.forInstance(dir, "media_bridge.ps1", 1111L);
        MediaBridge.Paths b = MediaBridge.Paths.forInstance(dir, "media_bridge.ps1", 2222L);
        assertNotEquals(a.commandFile(), b.commandFile());
        assertNotEquals(a.sourceFile(), b.sourceFile());
        assertNotEquals(a.script(), b.script());
        assertNotEquals(a.log(), b.log());
        assertTrue(a.commandFile().getFileName().toString().contains("1111"));
        assertTrue(a.script().getFileName().toString().endsWith(".ps1"), "PowerShell needs the .ps1 extension");
        assertEquals(a.thumbDir(), b.thumbDir());
        assertEquals(1111L, MediaBridge.Paths.ownerPid(a.commandFile().getFileName().toString()));
        assertEquals(-1L, MediaBridge.Paths.ownerPid("covers"));
    }
}
