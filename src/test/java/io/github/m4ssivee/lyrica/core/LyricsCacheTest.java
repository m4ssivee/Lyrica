package io.github.m4ssivee.lyrica.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LyricsCacheTest {
    @Test
    void oldEntriesArePrunedAndRecentOnesKept(@TempDir Path dir) throws Exception {
        Path old = dir.resolve("a.json");
        Path recent = dir.resolve("b.json");
        Path other = dir.resolve("keep.txt");
        Files.writeString(old, "{}");
        Files.writeString(recent, "{}");
        Files.writeString(other, "x");
        long now = System.currentTimeMillis();
        Files.setLastModifiedTime(old, FileTime.fromMillis(now - 100L * 86_400_000L));
        Files.setLastModifiedTime(other, FileTime.fromMillis(now - 100L * 86_400_000L));
        assertEquals(1, new LyricsCache(dir).prune(90L * 86_400_000L, now));
        assertFalse(Files.exists(old));
        assertTrue(Files.exists(recent));
        assertTrue(Files.exists(other));
    }
}
