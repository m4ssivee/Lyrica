package io.github.m4ssivee.lyrica.core;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;

public interface LyricsLoader {
    CompletableFuture<LrcLibClient.Result> load(NowPlaying np);

    final class Cached implements LyricsLoader {
        /** A miss is remembered for 10 minutes only, so a fixed database or cleaner gets a new chance. */
        static final long MISS_MEMORY_MS = 600000L;
        private final LrcLibClient client;
        private final LyricsCache cache;
        private final Executor executor;
        private final LongSupplier clock;
        private final Map<String, Long> misses = new ConcurrentHashMap<>();

        public Cached(LrcLibClient client, LyricsCache cache, Executor executor, LongSupplier clock) {
            this.client = client;
            this.cache = cache;
            this.executor = executor;
            this.clock = clock;
        }

        @Override
        public CompletableFuture<LrcLibClient.Result> load(NowPlaying track) {
            String key = LrcLibClient.cacheKey(track.title(), track.artist(), track.album(), track.durMs()) + "|w";
            return CompletableFuture.supplyAsync(() -> this.resolve(track, key), this.executor);
        }

        private LrcLibClient.Result resolve(NowPlaying track, String key) {
            Optional<Lyrics> cached = this.cache.load(key);
            if (cached.isPresent()) {
                Lyrics l = cached.get();
                return new LrcLibClient.Result(l.isInstrumental() ? LrcLibClient.Result.Status.INSTRUMENTAL : LrcLibClient.Result.Status.FOUND, l, "");
            }

            Long missAt = this.misses.get(key);
            if (missAt != null && this.clock.getAsLong() - missAt < MISS_MEMORY_MS) {
                return new LrcLibClient.Result(LrcLibClient.Result.Status.NOT_FOUND, Lyrics.EMPTY, "");
            }

            LrcLibClient.Result r = this.client.lookup(track.title(), track.artist(), track.album(), track.durMs(), track.app());
            switch (r.status()) {
                case FOUND:
                case INSTRUMENTAL:
                    this.cache.store(key, r.lyrics());
                    break;
                case NOT_FOUND:
                    this.misses.put(key, this.clock.getAsLong());
                case ERROR:
            }

            return r;
        }
    }
}
