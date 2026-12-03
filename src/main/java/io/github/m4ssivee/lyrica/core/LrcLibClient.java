package io.github.m4ssivee.lyrica.core;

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
    private static final Pattern TITLE_SUFFIX = Pattern.compile(
        "(?i)\\s*[-–—]\\s*(\\d{4}\\s+)?(remaster(ed)?|remix|live|mono|stereo|single version|radio edit|album version|deluxe|bonus track|explicit|clean|version).*$"
    );
    private static final Pattern BRACKETS = Pattern.compile(
        "(?i)\\s*[(\\[](feat\\.?|ft\\.?|featuring|with|remaster(ed)?|live|deluxe|explicit|clean|official|lyrics?|video|audio|mono|stereo|\\d{4}).*?[)\\]]"
    );
    private final LrcLibClient.HttpGetter http;
    private boolean transientFailure;
    private boolean searchFailed;

    public LrcLibClient(LrcLibClient.HttpGetter http) {
        this(http, 700L);
    }

    LrcLibClient(LrcLibClient.HttpGetter http, long retryDelayMs) {
        this.http = new LrcLibClient.RetryingGetter(http, retryDelayMs);
    }

    public LrcLibClient.Result lookup(String title, String artist, String album, long durationMs) {
        return this.lookup(title, artist, album, durationMs, "");
    }

    /**
     * Finds synced lyrics. Players such as Spotify report clean tags, so their raw tags are tried first.
     * Browsers (YouTube, YouTube Music) report the video title and the channel name, so for them, and as a
     * fallback for everyone, the cleaned title/artist go through: exact get, search by track+artist,
     * free-text search, NetEase, then a title-only search. A record is used only when its title is close
     * and, if a duration is known, it lies within the tolerance (wider for browsers).
     */
    public synchronized LrcLibClient.Result lookup(String title, String artist, String album, long durationMs, String app) {
        if (title == null || title.isBlank()) {
            return LrcLibClient.Result.notFound();
        }

        try {
            this.transientFailure = false;
            this.searchFailed = false;
            boolean browser = TitleCleaner.isBrowser(app);
            TitleCleaner.Cleaned c = TitleCleaner.clean(title, artist, browser);
            long durationSec = Math.round(durationMs / 1000.0);
            SongMatch.Target target = new SongMatch.Target(c, browser, durationSec);
            long trusted = browser ? 0L : target.durationSec;
            Set<String> tried = new HashSet<>();
            LrcLibClient.Result hit;
            if (!browser) {
                hit = this.exact(title, artist, album, trusted, target, tried);
                if (hit != null) {
                    return this.withWordTiming(hit, c, target);
                }

                String cleaned = cleanTitle(title);
                hit = this.exact(cleaned, artist, album, trusted, target, tried);
                if (hit == null) {
                    hit = this.exact(cleaned, firstArtist(artist), album, trusted, target, tried);
                }

                if (hit != null) {
                    return this.withWordTiming(hit, c, target);
                }
            }

            if (!c.artist().isEmpty()) {
                hit = this.exact(c.title(), c.artistFull(), "", trusted, target, tried);
                if (hit == null) {
                    hit = this.exact(c.title(), c.artist(), "", trusted, target, tried);
                }

                if (hit != null) {
                    return this.withWordTiming(hit, c, target);
                }

                hit = this.search("track_name=" + enc(c.title()) + "&artist_name=" + enc(c.artist()), target, false, tried);
                if (hit == null) {
                    hit = this.search("q=" + enc(c.query()), target, false, tried);
                }

                if (hit != null) {
                    return this.withWordTiming(hit, c, target);
                }
            }

            if (c.hasAlt() && !c.altArtist().isEmpty()) {
                TitleCleaner.Cleaned alt = TitleCleaner.clean(c.altTitle(), c.altArtist(), false);
                SongMatch.Target altTarget = new SongMatch.Target(alt, browser, durationSec);
                hit = this.search("track_name=" + enc(alt.title()) + "&artist_name=" + enc(alt.artist()), altTarget, false, tried);
                if (hit != null) {
                    return this.withWordTiming(hit, alt, altTarget);
                }
            }

            Lyrics other = new NeteaseClient(this.http).find(c.title(), c.artist(), target.durationSec, target.toleranceSec);
            if (!other.isEmpty()) {
                return this.withWordTiming(LrcLibClient.Result.found(other), c, target);
            }

            hit = this.search("track_name=" + enc(c.title()), target, true, tried);
            if (hit == null && !c.core().equals(c.title())) {
                hit = this.search("track_name=" + enc(c.core()), target, true, tried);
            }

            if (hit != null) {
                return this.withWordTiming(hit, c, target);
            }

            return !this.searchFailed && !this.transientFailure
                ? LrcLibClient.Result.notFound()
                : LrcLibClient.Result.error("LRCLIB is not answering right now");
        } catch (Exception e) {
            return LrcLibClient.Result.error(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /** LRCLIB's exact match, checked against the target; null when absent or unusable. */
    private LrcLibClient.Result exact(String title, String artist, String album, long durationSec, SongMatch.Target target, Set<String> tried)
        throws Exception {
        if (title == null || title.isBlank() || artist == null || artist.isBlank()) {
            return null;
        }

        StringBuilder url = new StringBuilder(BASE_URL).append("get?track_name=").append(enc(title.strip()));
        url.append("&artist_name=").append(enc(artist.strip()));
        if (album != null && !album.isBlank()) {
            url.append("&album_name=").append(enc(album.strip()));
        }

        if (durationSec > 0L) {
            url.append("&duration=").append(durationSec);
        }

        if (!tried.add(url.toString())) {
            return null;
        }

        LrcLibClient.HttpResult r = this.http.get(url.toString());
        if (r.status() == 404) {
            return null;
        }

        if (r.status() != 200) {
            this.transientFailure = true;
            return null;
        }

        JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
        if (!hasSynced(o) && !isInstrumental(o)) {
            return null;
        }

        if (target.judge(str(o, "trackName"), str(o, "artistName"), number(o, "duration"), false) == Double.NEGATIVE_INFINITY) {
            return null;
        }

        LrcLibClient.Result res = fromRecord(o);
        return res.status() == LrcLibClient.Result.Status.NOT_FOUND ? null : res;
    }

    /** Best acceptable synced record of one LRCLIB search; null when none. */
    private LrcLibClient.Result search(String query, SongMatch.Target target, boolean titleOnly, Set<String> tried) throws Exception {
        String url = BASE_URL + "search?" + query;
        if (!tried.add(url)) {
            return null;
        }

        LrcLibClient.HttpResult r = this.http.get(url);
        if (r.status() != 200) {
            this.searchFailed |= r.status() != 404;
            return null;
        }

        JsonObject best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonArray()) {
            JsonObject o = e.getAsJsonObject();
            if (hasSynced(o) || isInstrumental(o)) {
                double score = target.judge(str(o, "trackName"), str(o, "artistName"), number(o, "duration"), titleOnly);
                if (score > bestScore) {
                    bestScore = score;
                    best = o;
                }
            }
        }

        if (best == null) {
            return null;
        }

        LrcLibClient.Result res = fromRecord(best);
        return res.status() == LrcLibClient.Result.Status.NOT_FOUND ? null : res;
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

    private LrcLibClient.Result withWordTiming(LrcLibClient.Result found, TitleCleaner.Cleaned c, SongMatch.Target target) {
        if (found.status() != LrcLibClient.Result.Status.FOUND) {
            return found;
        }

        Lyrics timed = new NeteaseClient(this.http).wordTimed(c.title(), c.artist(), target.durationSec, target.toleranceSec);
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
