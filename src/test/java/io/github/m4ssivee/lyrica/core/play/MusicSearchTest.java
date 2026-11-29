package io.github.m4ssivee.lyrica.core.play;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.m4ssivee.lyrica.core.MediaBridge;
import org.junit.jupiter.api.Test;

class MusicSearchTest {
    @Test
    void looksUntilTheHelperAnswersHoweverLongItTakes() {
        assertEquals(MusicSearch.State.LOOKING, MusicSearch.of(false, MediaBridge.Status.RUNNING, false));
        assertEquals(MusicSearch.State.LOOKING, MusicSearch.of(false, MediaBridge.Status.STOPPED, false));
        assertEquals(MusicSearch.State.NONE, MusicSearch.of(false, MediaBridge.Status.RUNNING, true));
        assertEquals(MusicSearch.State.FOUND, MusicSearch.of(true, MediaBridge.Status.RUNNING, true));
    }

    @Test
    void unsupportedOrFailedSaysSoAtOnce() {
        assertEquals(MusicSearch.State.UNSUPPORTED, MusicSearch.of(false, MediaBridge.Status.UNSUPPORTED, false));
        assertEquals(MusicSearch.State.FAILED, MusicSearch.of(false, MediaBridge.Status.FAILED, false));
    }
}
