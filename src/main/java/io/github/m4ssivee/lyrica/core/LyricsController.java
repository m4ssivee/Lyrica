package io.github.m4ssivee.lyrica.core;

import java.util.concurrent.CompletableFuture;

public final class LyricsController {
    private static final int UNKNOWN = -2;
    private final LyricsLoader loader;
    private final LyricsController.Listener listener;
    private String trackKey;
    private NowPlaying track = NowPlaying.NONE;
    private CompletableFuture<LrcLibClient.Result> pending;
    private LyricsController.LoadState state = LyricsController.LoadState.NONE;
    private Lyrics lyrics = Lyrics.EMPTY;
    private String errorMessage = "";
    private int currentIndex = -2;
    private long lineChangeMs;
    private long trackChangeMs;
    private boolean wasPlaying;

    public LyricsController(LyricsLoader loader, LyricsController.Listener listener) {
        this.loader = loader;
        this.listener = listener;
    }

    public void update(NowPlaying np, long nowMs, int offsetMs) {
        if (np != null && np.hasTrack()) {
            this.track = np;
            String key = np.trackKey();
            if (!key.equals(this.trackKey)) {
                this.startTrack(np, key, nowMs);
            }

            this.applyLoadedLyrics();
            boolean playing = np.isPlaying();
            if (this.state == LyricsController.LoadState.FOUND) {
                if (!playing) {
                    if (this.wasPlaying) {
                        this.listener.gap(nowMs);
                        this.currentIndex = -2;
                    }
                } else {
                    long position = np.positionAt(nowMs) + offsetMs;
                    int index = this.lyrics.indexAt(position);
                    if (index != this.currentIndex) {
                        boolean forward = this.currentIndex == -2 || index > this.currentIndex;
                        this.currentIndex = index;
                        this.lineChangeMs = nowMs;
                        String text = this.lyrics.textAt(index);
                        if (index >= 0 && !text.isBlank()) {
                            this.listener.lineChanged(index, text, forward, nowMs);
                        } else {
                            this.listener.gap(nowMs);
                        }
                    }
                }
            }

            this.wasPlaying = playing;
        } else {
            if (this.trackKey != null) {
                this.reset(nowMs);
            }
        }
    }

    private void startTrack(NowPlaying np, String key, long nowMs) {
        this.trackKey = key;
        this.trackChangeMs = nowMs;
        this.lyrics = Lyrics.EMPTY;
        this.errorMessage = "";
        this.currentIndex = -2;
        this.lineChangeMs = nowMs;
        this.wasPlaying = false;
        this.state = LyricsController.LoadState.LOADING;
        this.pending = this.loader.load(np);
        this.listener.trackChanged(np, nowMs);
        this.listener.gap(nowMs);
    }

    private void applyLoadedLyrics() {
        if (this.pending != null && this.pending.isDone()) {
            CompletableFuture<LrcLibClient.Result> done = this.pending;
            this.pending = null;

            try {
                LrcLibClient.Result r = done.getNow(null);
                if (r == null) {
                    this.state = LyricsController.LoadState.ERROR;
                    return;
                }

                this.lyrics = r.lyrics();
                this.errorMessage = r.message();

                this.state = switch (r.status()) {
                    case FOUND -> LyricsController.LoadState.FOUND;
                    case INSTRUMENTAL -> LyricsController.LoadState.INSTRUMENTAL;
                    case NOT_FOUND -> LyricsController.LoadState.NOT_FOUND;
                    case ERROR -> LyricsController.LoadState.ERROR;
                };
            } catch (RuntimeException e) {
                this.state = LyricsController.LoadState.ERROR;
                this.errorMessage = String.valueOf(e.getMessage());
            }

            this.currentIndex = -2;
        }
    }

    private void reset(long nowMs) {
        this.trackKey = null;
        this.track = NowPlaying.NONE;
        this.pending = null;
        this.state = LyricsController.LoadState.NONE;
        this.lyrics = Lyrics.EMPTY;
        this.currentIndex = -2;
        this.wasPlaying = false;
        this.listener.gap(nowMs);
    }

    public LyricsController.LoadState state() {
        return this.state;
    }

    public Lyrics lyrics() {
        return this.lyrics;
    }

    public NowPlaying track() {
        return this.track;
    }

    public int currentIndex() {
        return this.currentIndex;
    }

    public long lineChangeMs() {
        return this.lineChangeMs;
    }

    public long trackChangeMs() {
        return this.trackChangeMs;
    }

    public String errorMessage() {
        return this.errorMessage;
    }

    public interface Listener {
        void trackChanged(NowPlaying np, long nowMs);

        void lineChanged(int index, String text, boolean forward, long nowMs);

        void gap(long nowMs);
    }

    public enum LoadState {
        NONE,
        LOADING,
        FOUND,
        INSTRUMENTAL,
        NOT_FOUND,
        ERROR;
    }
}
