package io.github.m4ssivee.lyrica.core.play;

import io.github.m4ssivee.lyrica.core.MediaBridge;

/** What the welcome screen says about finding a music player: driven by the bridge, not by a timer. */
public final class MusicSearch {
    public enum State {
        FOUND,
        LOOKING,
        NONE,
        UNSUPPORTED,
        FAILED
    }

    private MusicSearch() {
    }

    public static MusicSearch.State of(boolean hasTrack, MediaBridge.Status status, boolean answered) {
        if (hasTrack) {
            return MusicSearch.State.FOUND;
        }
        if (status == MediaBridge.Status.UNSUPPORTED) {
            return MusicSearch.State.UNSUPPORTED;
        }
        if (status == MediaBridge.Status.FAILED) {
            return MusicSearch.State.FAILED;
        }
        return answered ? MusicSearch.State.NONE : MusicSearch.State.LOOKING;
    }
}
