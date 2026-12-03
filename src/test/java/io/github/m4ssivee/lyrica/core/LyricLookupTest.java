package io.github.m4ssivee.lyrica.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Offline: every request goes to a fake getter. The lyric text below is made up. */
class LyricLookupTest {
    private static final String SYNCED = "[00:01.00]first made up line\n[00:04.00]second made up line\n[00:08.00]third made up line\n";

    /** Records every URL; answers with the first route whose key the URL contains, else 404. */
    private static final class FakeHttp implements LrcLibClient.HttpGetter {
        final List<String> urls = new ArrayList<>();
        final Map<String, Function<String, LrcLibClient.HttpResult>> routes = new HashMap<>();
        final List<String> order = new ArrayList<>();

        FakeHttp on(String contains, String body) {
            this.order.add(contains);
            this.routes.put(contains, u -> new LrcLibClient.HttpResult(200, body));
            return this;
        }

        @Override
        public LrcLibClient.HttpResult get(String url) {
            this.urls.add(url);
            for (String k : this.order) {
                if (url.contains(k)) {
                    return this.routes.get(k).apply(url);
                }
            }

            return new LrcLibClient.HttpResult(404, "");
        }

        List<String> lrclib() {
            return this.urls.stream().filter(u -> u.startsWith(LrcLibClient.BASE_URL)).toList();
        }
    }

    private static JsonObject record(long id, String title, String artist, double duration, boolean synced) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("trackName", title);
        o.addProperty("artistName", artist);
        o.addProperty("duration", duration);
        o.addProperty("instrumental", false);
        o.addProperty("plainLyrics", "made up");
        if (synced) {
            o.addProperty("syncedLyrics", SYNCED);
        }

        return o;
    }

    private static String array(JsonObject... records) {
        JsonArray a = new JsonArray();
        for (JsonObject r : records) {
            a.add(r);
        }

        return a.toString();
    }

    private static LrcLibClient client(FakeHttp http) {
        return new LrcLibClient(http, 0L);
    }

    @Test
    void youtubeVideoTitleIsFoundUnderTheRealArtistAndTitle() {
        FakeHttp http = new FakeHttp().on("search?track_name=Hello&artist_name=Adele", array(record(1, "Hello", "Adele", 295, true)));
        LrcLibClient.Result r = client(http).lookup("Adele - Hello (Official Video)", "AdeleVEVO", "", 0L, "chrome.exe");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
        for (String u : http.urls) {
            assertFalse(u.contains("VEVO") || u.contains("Official"), u);
        }
    }

    @Test
    void stepsRunInOrderForABrowser() {
        FakeHttp http = new FakeHttp();
        LrcLibClient.Result r = client(http).lookup("Artist - Song (Official Video)", "ArtistVEVO", "", 200_000L, "msedge");
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, r.status());
        List<String> u = http.urls;
        int get = indexOf(u, "api/get?track_name=Song&artist_name=Artist");
        int track = indexOf(u, "api/search?track_name=Song&artist_name=Artist");
        int q = indexOf(u, "api/search?q=Artist%20Song");
        int netease = indexOf(u, "music.163.com/api/search");
        int titleOnly = u.indexOf(LrcLibClient.BASE_URL + "search?track_name=Song");
        assertTrue(get >= 0 && get < track && track < q && q < netease && netease < titleOnly, String.join("\n", u));
        assertFalse(u.get(get).contains("duration="), "a browser's duration is not used for the exact get");
    }

    private static int indexOf(List<String> urls, String part) {
        for (int i = 0; i < urls.size(); i++) {
            if (urls.get(i).contains(part)) {
                return i;
            }
        }

        return -1;
    }

    @Test
    void pipeTitleWithArtistAfterIsFound() {
        FakeHttp http = new FakeHttp().on("search?track_name=Blinding%20Lights&artist_name=The%20Weeknd", array(record(2, "Blinding Lights", "The Weeknd", 200, true)));
        LrcLibClient.Result r = client(http).lookup("Blinding Lights | The Weeknd", "Fan Uploads", "", 0L, "firefox");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
    }

    @Test
    void browserDurationAllowsEightSecondsButNotMore() {
        FakeHttp near = new FakeHttp().on("search?", array(record(3, "Song", "Artist", 207, true)));
        assertEquals(LrcLibClient.Result.Status.FOUND, client(near).lookup("Artist - Song", "Artist", "", 200_000L, "chrome").status());
        FakeHttp far = new FakeHttp().on("search?", array(record(3, "Song", "Artist", 210, true)));
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, client(far).lookup("Artist - Song", "Artist", "", 200_000L, "chrome").status());
    }

    @Test
    void playerDurationAllowsFourSeconds() {
        FakeHttp near = new FakeHttp().on("search?", array(record(4, "Song", "Artist", 204, true)));
        assertEquals(LrcLibClient.Result.Status.FOUND, client(near).lookup("Song", "Artist", "", 200_000L, "Spotify.exe").status());
        FakeHttp far = new FakeHttp().on("search?", array(record(4, "Song", "Artist", 206, true)));
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, client(far).lookup("Song", "Artist", "", 200_000L, "Spotify.exe").status());
    }

    @Test
    void anAdLengthDurationIsIgnored() {
        FakeHttp http = new FakeHttp().on("search?", array(record(5, "Song", "Artist", 215, true)));
        assertEquals(LrcLibClient.Result.Status.FOUND, client(http).lookup("Artist - Song", "ArtistVEVO", "", 15_000L, "chrome").status());
    }

    @Test
    void lowTitleSimilarityIsRejected() {
        FakeHttp http = new FakeHttp().on("search?", array(record(6, "Something Else Entirely", "Artist", 200, true)));
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, client(http).lookup("Artist - Song", "ArtistVEVO", "", 0L, "chrome").status());
    }

    @Test
    void syncedRecordIsPreferredAndRemixIsAvoided() {
        FakeHttp http = new FakeHttp().on(
            "search?track_name=Song&artist_name=Artist",
            array(record(7, "Song", "Artist", 200, false), record(8, "Song (Remix)", "Artist", 200, true), record(9, "Song", "Artist", 201, true))
        );
        LrcLibClient.Result r = client(http).lookup("Artist - Song (Official Audio)", "Artist - Topic", "", 0L, "chrome");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
        assertEquals(3, r.lyrics().lines().stream().filter(l -> !l.isBlank()).count());
    }

    @Test
    void labelChannelFallsBackToTitleOnlySearch() {
        FakeHttp http = new FakeHttp().on("search?track_name=Mr.%20Brightside", array(record(10, "Mr. Brightside", "The Killers", 222, true)));
        LrcLibClient.Result r = client(http).lookup("Mr. Brightside (Official Video)", "Some Label Records", "", 0L, "chrome");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
    }

    @Test
    void neteaseIsTriedBeforeTheTitleOnlySearch() {
        JsonObject song = new JsonObject();
        song.addProperty("id", 42);
        song.addProperty("name", "Şımarık");
        song.addProperty("duration", 236000);
        JsonArray artists = new JsonArray();
        JsonObject a = new JsonObject();
        a.addProperty("name", "Tarkan");
        artists.add(a);
        song.add("artists", artists);
        JsonArray songs = new JsonArray();
        songs.add(song);
        JsonObject result = new JsonObject();
        result.add("songs", songs);
        JsonObject root = new JsonObject();
        root.add("result", result);
        StringBuilder lrc = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            lrc.append(String.format("[00:%02d.00]made up line %d\n", i * 3, i));
        }

        JsonObject lyric = new JsonObject();
        JsonObject inner = new JsonObject();
        inner.addProperty("lyric", lrc.toString());
        lyric.add("lrc", inner);
        FakeHttp http = new FakeHttp().on("music.163.com/api/search", root.toString()).on("music.163.com/api/song/lyric?", lyric.toString());
        LrcLibClient.Result r = client(http).lookup("Tarkan - Şımarık (Sözleri / Lyrics)", "Turkish Lyrics Channel", "", 0L, "chrome");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
        assertTrue(http.urls.stream().noneMatch(u -> u.endsWith("api/search?track_name=%C5%9E%C4%B1mar%C4%B1k")), "title-only search not needed");
    }

    @Test
    void turkishLettersArePercentEncodedAsUtf8InEveryRequest() {
        FakeHttp http = new FakeHttp();
        client(http).lookup("Müslüm Gürses - Paramparça (Resmi Video)", "Müslüm Gürses Resmi", "", 0L, "chrome");
        client(http).lookup("İstanbul'u Dinliyorum Şğüöçı", "Sıla", "Ağaç", 180_000L, "Spotify.exe");
        assertFalse(http.urls.isEmpty());
        for (String u : http.urls) {
            assertTrue(u.chars().allMatch(ch -> ch > 0x20 && ch < 0x7f), "not ASCII: " + u);
            URI.create(u);
        }

        assertTrue(http.urls.stream().anyMatch(u -> u.contains("Parampar%C3%A7a")));
        assertTrue(http.urls.stream().anyMatch(u -> u.contains("M%C3%BCsl%C3%BCm%20G%C3%BCrses")));
        assertTrue(http.urls.stream().anyMatch(u -> u.contains("S%C4%B1la")));
        assertTrue(http.urls.stream().anyMatch(u -> u.contains("%C4%B0stanbul")));
        boolean neteaseSeen = false;
        for (String u : http.urls) {
            String query = u.substring(u.indexOf('?') + 1);
            for (String kv : query.split("&")) {
                String value = URLDecoder.decode(kv.substring(kv.indexOf('=') + 1), StandardCharsets.UTF_8);
                if (kv.startsWith("artist_name=") && u.contains("Parampar%C3%A7a")) {
                    assertEquals("Müslüm Gürses", value);
                }

                if (kv.startsWith("album_name=")) {
                    assertEquals("Ağaç", value);
                }

                if (u.contains("music.163.com/api/search") && kv.startsWith("s=")) {
                    neteaseSeen = true;
                    assertTrue(value.contains("Gürses") || value.contains("Sıla") || value.contains("İstanbul"), value);
                }
            }
        }

        assertTrue(neteaseSeen);
    }

    @Test
    void spotifyTagsAreStillTriedRawFirst() {
        FakeHttp http = new FakeHttp().on("api/get?", record(11, "Song (Live)", "Artist", 200, true).toString());
        LrcLibClient.Result r = client(http).lookup("Song (Live)", "Artist", "Album", 200_000L, "Spotify.exe");
        assertEquals(LrcLibClient.Result.Status.FOUND, r.status());
        assertTrue(http.lrclib().get(0).contains("get?track_name=Song%20%28Live%29&artist_name=Artist&album_name=Album&duration=200"), http.lrclib().get(0));
    }

    @Test
    void serverErrorsAreReportedAsErrorsNotMisses() {
        FakeHttp http = new FakeHttp();
        http.order.add("lrclib.net");
        http.routes.put("lrclib.net", u -> new LrcLibClient.HttpResult(503, ""));
        assertEquals(LrcLibClient.Result.Status.ERROR, client(http).lookup("Artist - Song", "ArtistVEVO", "", 0L, "chrome").status());
    }

    @Test
    void missesAreRememberedForTenMinutesOnly(@TempDir Path dir) {
        FakeHttp http = new FakeHttp();
        AtomicLong now = new AtomicLong(1_000_000L);
        LyricsLoader.Cached loader = new LyricsLoader.Cached(client(http), new LyricsCache(dir), Runnable::run, now::get);
        NowPlaying np = new NowPlaying("Playing", "Artist - Song (Official Video)", "ArtistVEVO", "", 0L, 0L, 0L, "chrome", "", 0L);
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, loader.load(np).join().status());
        int calls = http.urls.size();
        now.addAndGet(9 * 60_000L);
        assertEquals(LrcLibClient.Result.Status.NOT_FOUND, loader.load(np).join().status());
        assertEquals(calls, http.urls.size(), "remembered miss: no network");
        now.addAndGet(2 * 60_000L);
        loader.load(np).join();
        assertTrue(http.urls.size() > calls, "after 10 minutes the song is looked up again");
    }
}
