package io.github.m4ssivee.lyrica.core;

public final class NowPlayingTracker {
    private NowPlaying last = NowPlaying.NONE;

    public synchronized NowPlaying accept(NowPlaying raw, long nowMs) {
        boolean sameState = this.last != NowPlaying.NONE
            && this.last.trackKey().equals(raw.trackKey())
            && this.last.status().equals(raw.status())
            && this.last.posMs() == raw.posMs()
            && this.last.updatedMs() == raw.updatedMs();
        NowPlaying stamped = raw.withReceivedMs(sameState ? this.last.receivedMs() : nowMs);
        this.last = stamped;
        return stamped;
    }

    public synchronized NowPlaying last() {
        return this.last;
    }
}
