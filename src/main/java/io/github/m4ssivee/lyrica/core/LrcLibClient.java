package io.github.m4ssivee.lyrica.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class LrcLibClient {
    public static final String BASE_URL = "https://lrclib.net/api/";
    private static final double DURATION_TOLERANCE_SEC = 6.0;
    private static final Pattern TITLE_SUFFIX = Pattern.compile(
        "(?i)\\s*[-–—]\\s*(\\d{4}\\s+)?(remaster(ed)?|remix|live|mono|stereo|single version|radio edit|album version|deluxe|bonus track|explicit|clean|version).*$"
    );
    private static final Pattern BRACKETS = Pattern.compile(
        "(?i)\\s*[(\\[](feat\\.?|ft\\.?|featuring|with|remaster(ed)?|live|deluxe|explicit|clean|official|lyrics?|video|audio|mono|stereo|\\d{4}).*?[)\\]]"
    );
    private final LrcLibClient.HttpGetter http;
    private boolean transientFailure;

    public LrcLibClient(LrcLibClient.HttpGetter http) {
        this(http, 700L);
    }

    LrcLibClient(LrcLibClient.HttpGetter http, long retryDelayMs) {
        this.http = new LrcLibClient.RetryingGetter(http, retryDelayMs);
    }

    public synchronized LrcLibClient.Result lookup(String title, String artist, String album, long durationMs) {
        if (title != null && !title.isBlank()) {
            try {
                this.transientFailure = false;
                long durationSec = Math.round(durationMs / 1000.0);
                String cleaned = cleanTitle(title);
                String mainArtist = firstArtist(artist);
                LrcLibClient.Result exact = this.get(title, artist, album, durationSec);
                if (exact != null) {
                    return this.withWordTiming(exact, title, artist, durationSec);
                }

                if (!cleaned.equals(title)) {
                    LrcLibClient.Result viaCleaned = this.get(cleaned, artist, album, durationSec);
                    if (viaCleaned != null) {
                        return this.withWordTiming(viaCleaned, title, artist, durationSec);
                    }
                }

                if (!mainArtist.equals(artist == null ? "" : artist.strip())) {
                    LrcLibClient.Result viaMainArtist = this.get(cleaned, mainArtist, album, durationSec);
                    if (viaMainArtist != null) {
                        return this.withWordTiming(viaMainArtist, title, artist, durationSec);
                    }
                }

                List<String> titles = SongMatch.titleVariants(title);
                List<String> artists = SongMatch.artistVariants(artist);
                String searchTitle = cleaned.isBlank() ? title : cleaned;
                List<String> queries = new ArrayList<>();
                if (!mainArtist.isEmpty()) {
                    queries.add("track_name=" + enc(searchTitle) + "&artist_name=" + enc(mainArtist));
                    queries.add("q=" + enc((searchTitle + " " + mainArtist).strip()));
                }

                queries.add("track_name=" + enc(searchTitle));

                for (String t : titles) {
                    if (!t.equals(searchTitle) && !t.equals(title.strip())) {
                        queries.add("q=" + enc((t + " " + mainArtist).strip()));
                    }
                }

                JsonObject best = null;
                double bestScore = -1.0;
                Set<Long> seen = new HashSet<>();
                boolean failed = false;

                for (String query : queries) {
                    LrcLibClient.HttpResult r = this.http.get("https://lrclib.net/api/search?" + query);
                    if (r.status() != 200) {
                        failed |= r.status() != 404;
                    } else {
                        for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonArray()) {
                            JsonObject o = e.getAsJsonObject();
                            if ((hasSynced(o) || isInstrumental(o)) && (!o.has("id") || seen.add(o.get("id").getAsLong()))) {
                                double t = SongMatch.bestTitle(titles, str(o, "trackName"));
                                double a = SongMatch.bestArtist(artists, str(o, "artistName"));
                                double dur = number(o, "duration");
                                double diff = durationSec > 0L && dur > 0.0 ? Math.abs(dur - durationSec) : 0.0;
                                if (SongMatch.acceptable(t, a)) {
                                    double score = SongMatch.score(t, a, diff, durationSec > 0L && dur > 0.0);
                                    if (score > bestScore) {
                                        bestScore = score;
                                        best = o;
                                    }
                                }
                            }
                        }

                        if (bestScore >= 3.0) {
                            break;
                        }
                    }
                }

                if (best != null && bestScore > 0.0) {
                    return this.withWordTiming(fromRecord(best), title, artist, durationSec);
                } else {
                    Lyrics other = new NeteaseClient(this.http).find(title, artist, durationSec);
                    if (!other.isEmpty()) {
                        return this.withWordTiming(LrcLibClient.Result.found(other), title, artist, durationSec);
                    } else {
                        return !failed && !this.transientFailure
                            ? LrcLibClient.Result.notFound()
                            : LrcLibClient.Result.error("LRCLIB is not answering right now");
                    }
                }
            } catch (Exception e) {
                return LrcLibClient.Result.error(e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        } else {
            return LrcLibClient.Result.notFound();
        }
    }

    public synchronized List<LrcLibClient.Candidate> candidates(String title, String artist) {
        if (title != null && !title.isBlank()) {
            StringBuilder url = new StringBuilder("https://lrclib.net/api/").append("search?track_name=").append(enc(title.strip()));
            if (artist != null && !artist.isBlank()) {
                url.append("&artist_name=").append(enc(artist.strip()));
            }

            return this.candidateList(url.toString());
        } else {
            return new ArrayList<>();
        }
    }

    public synchronized List<LrcLibClient.Candidate> candidatesFor(String query) {
        return query != null && !query.isBlank() ? this.candidateList("https://lrclib.net/api/search?q=" + enc(query.strip())) : new ArrayList<>();
    }

    private List<LrcLibClient.Candidate> candidateList(String url) {
        List<LrcLibClient.Candidate> out = new ArrayList<>();

        try {
            LrcLibClient.HttpResult r = this.http.get(url);
            if (r.status() != 200) {
                return out;
            }

            for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (o.has("id") && !o.get("id").isJsonNull()) {
                    out.add(
                        new LrcLibClient.Candidate(
                            o.get("id").getAsLong(), str(o, "trackName"), str(o, "artistName"), Math.round(number(o, "duration") * 1000.0), hasSynced(o)
                        )
                    );
                }
            }

            return out;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public synchronized LrcLibClient.Result byId(long id) {
        try {
            LrcLibClient.HttpResult r = this.http.get("https://lrclib.net/api/get/" + id);
            if (r.status() == 404) {
                return LrcLibClient.Result.notFound();
            } else {
                return r.status() != 200
                    ? LrcLibClient.Result.error("LRCLIB returned HTTP " + r.status())
                    : fromRecord(JsonParser.parseString(r.body()).getAsJsonObject());
            }
        } catch (Exception e) {
            return LrcLibClient.Result.error(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private LrcLibClient.Result withWordTiming(LrcLibClient.Result found, String title, String artist, long durationSec) {
        if (found.status() != LrcLibClient.Result.Status.FOUND) {
            return found;
        }

        Lyrics timed = new NeteaseClient(this.http).wordTimed(title, artist, durationSec);
        if (timed.isEmpty()) {
            return found;
        }

        Lyrics aligned = TimingAlign.align(found.lyrics(), timed);
        return aligned.isEmpty() ? found : LrcLibClient.Result.found(aligned);
    }

    static String firstArtist(String artist) {
        if (artist == null) {
            return "";
        }

        String first = artist.split("(?i)\\s*(,|&|;|/|\\sfeat\\.?\\s|\\sft\\.?\\s|\\sx\\s)\\s*")[0];
        return first.strip();
    }

    private LrcLibClient.Result get(String title, String artist, String album, long durationSec) throws Exception {
        StringBuilder url = new StringBuilder("https://lrclib.net/api/").append("get?track_name=").append(enc(title));
        if (artist != null && !artist.isBlank()) {
            url.append("&artist_name=").append(enc(artist));
        }

        if (album != null && !album.isBlank()) {
            url.append("&album_name=").append(enc(album));
        }

        if (durationSec > 0L) {
            url.append("&duration=").append(durationSec);
        }

        LrcLibClient.HttpResult r = this.http.get(url.toString());
        if (r.status() == 404) {
            return null;
        } else if (r.status() != 200) {
            this.transientFailure = true;
            return null;
        } else {
            return fromRecord(JsonParser.parseString(r.body()).getAsJsonObject());
        }
    }

    private LrcLibClient.Result search(String query, long durationSec) throws Exception {
        StringBuilder url = new StringBuilder("https://lrclib.net/api/").append("search?").append(query);
        LrcLibClient.HttpResult r = this.http.get(url.toString());
        if (r.status() == 404) {
            return LrcLibClient.Result.notFound();
        }

        if (r.status() != 200) {
            return LrcLibClient.Result.error("LRCLIB search returned HTTP " + r.status());
        }

        JsonArray array = JsonParser.parseString(r.body()).getAsJsonArray();
        JsonObject best = null;
        double bestDiff = Double.MAX_VALUE;

        for (JsonElement e : array) {
            JsonObject o = e.getAsJsonObject();
            if (hasSynced(o) || isInstrumental(o)) {
                double duration = number(o, "duration");
                double diff = durationSec > 0L && duration > 0.0 ? Math.abs(duration - durationSec) : 0.0;
                if ((durationSec <= 0L || !(duration > 0.0) || !(diff > 6.0)) && diff < bestDiff) {
                    bestDiff = diff;
                    best = o;
                }
            }
        }

        return best == null ? LrcLibClient.Result.notFound() : fromRecord(best);
    }

    private static LrcLibClient.Result fromRecord(JsonObject o) {
        if (isInstrumental(o)) {
            return LrcLibClient.Result.instrumental();
        }

        if (!hasSynced(o)) {
            return LrcLibClient.Result.notFound();
        }

        Lyrics lyrics = LrcParser.parse(o.get("syncedLyrics").getAsString());
        return lyrics.isEmpty() ? LrcLibClient.Result.notFound() : LrcLibClient.Result.found(lyrics);
    }

    private static boolean hasSynced(JsonObject o) {
        JsonElement e = o.get("syncedLyrics");
        return e != null && !e.isJsonNull() && !e.getAsString().isBlank();
    }

    private static boolean isInstrumental(JsonObject o) {
        JsonElement e = o.get("instrumental");
        return e != null && !e.isJsonNull() && e.getAsBoolean();
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && !e.isJsonNull() ? e.getAsString() : "";
    }

    private static double number(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && !e.isJsonNull() ? e.getAsDouble() : 0.0;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public static String cleanTitle(String title) {
        String t = title;

        String before;
        do {
            before = t;
            t = BRACKETS.matcher(t).replaceAll("");
            t = TITLE_SUFFIX.matcher(t).replaceAll("");
        } while (!t.equals(before));

        t = t.strip();
        return t.isEmpty() ? title.strip() : t;
    }

    public static String cacheKey(String title, String artist, String album, long durationMs) {
        return (title + "|" + artist + "|" + album + "|" + Math.round(durationMs / 1000.0)).toLowerCase(Locale.ROOT);
    }

    public record Candidate(long id, String title, String artist, long durationMs, boolean synced) {
    }

    public interface HttpGetter {
        LrcLibClient.HttpResult get(String url) throws Exception;
    }

    public record HttpResult(int status, String body) {
    }

    public record Result(LrcLibClient.Result.Status status, Lyrics lyrics, String message) {
        static LrcLibClient.Result found(Lyrics l) {
            return new LrcLibClient.Result(LrcLibClient.Result.Status.FOUND, l, "");
        }

        static LrcLibClient.Result instrumental() {
            return new LrcLibClient.Result(LrcLibClient.Result.Status.INSTRUMENTAL, Lyrics.INSTRUMENTAL, "");
        }

        static LrcLibClient.Result notFound() {
            return new LrcLibClient.Result(LrcLibClient.Result.Status.NOT_FOUND, Lyrics.EMPTY, "");
        }

        static LrcLibClient.Result error(String message) {
            return new LrcLibClient.Result(LrcLibClient.Result.Status.ERROR, Lyrics.EMPTY, message);
        }

        public enum Status {
            FOUND,
            INSTRUMENTAL,
            NOT_FOUND,
            ERROR;
        }
    }

    private static final class RetryingGetter implements LrcLibClient.HttpGetter {
        private final LrcLibClient.HttpGetter inner;
        private final long delayMs;

        RetryingGetter(LrcLibClient.HttpGetter inner, long delayMs) {
            this.inner = inner;
            this.delayMs = delayMs;
        }

        @Override
        public LrcLibClient.HttpResult get(String url) throws Exception {
            LrcLibClient.HttpResult last = null;
            Exception failure = null;

            for (int attempt = 0; attempt < 3; attempt++) {
                if (attempt > 0 && this.delayMs > 0L) {
                    Thread.sleep(attempt * this.delayMs);
                }

                try {
                    last = this.inner.get(url);
                    failure = null;
                    if (last.status() != 429 && last.status() < 500) {
                        return last;
                    }
                } catch (IOException e) {
                    failure = e;
                }
            }

            if (failure != null) {
                throw failure;
            } else {
                return last;
            }
        }
    }
}
