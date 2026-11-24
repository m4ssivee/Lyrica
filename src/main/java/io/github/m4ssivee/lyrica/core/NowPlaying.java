package io.github.m4ssivee.lyrica.core;

public record NowPlaying(
    String status, String title, String artist, String album, long posMs, long durMs, long updatedMs, String app, String thumb, long receivedMs
) {
    public static final NowPlaying NONE = new NowPlaying("None", "", "", "", 0L, 0L, 0L, "", "", 0L);
    private static final long CLOCK_TOLERANCE_MS = 2000L;
    private static final long STALE_SLACK_MS = 60000L;

    public boolean isPlaying() {
        return "Playing".equalsIgnoreCase(this.status);
    }

    public boolean isPaused() {
        return "Paused".equalsIgnoreCase(this.status);
    }

    public boolean hasTrack() {
        return this.title != null && !this.title.isBlank() && (this.isPlaying() || this.isPaused() || "Stopped".equalsIgnoreCase(this.status));
    }

    public String trackKey() {
        return (this.title == null ? "" : this.title) + "|" + (this.artist == null ? "" : this.artist) + "|" + (this.album == null ? "" : this.album);
    }

    public long positionAt(long nowMs) {
        if (!this.isPlaying()) {
            return this.clamp(this.posMs);
        }

        long reference = this.referenceTime(nowMs);
        long position = this.posMs + Math.max(0L, nowMs - reference);
        return this.clamp(position);
    }

    private long referenceTime(long nowMs) {
        boolean plausible = this.updatedMs > 0L && nowMs - this.updatedMs >= -2000L && (this.durMs <= 0L || nowMs - this.updatedMs <= this.durMs + 60000L);
        return plausible ? this.updatedMs : (this.receivedMs > 0L ? this.receivedMs : nowMs);
    }

    private long clamp(long position) {
        long p = Math.max(0L, position);
        return this.durMs > 0L ? Math.min(p, this.durMs) : p;
    }

    public NowPlaying withReceivedMs(long received) {
        return new NowPlaying(this.status, this.title, this.artist, this.album, this.posMs, this.durMs, this.updatedMs, this.app, this.thumb, received);
    }
}
