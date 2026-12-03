package io.github.m4ssivee.lyrica.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class NeteaseClient {
    private static final Pattern CREDIT_LINE = Pattern.compile(
        "(?i)^\\s*(作词|作曲|编曲|制作人|词|曲|lyrics?|music|composer|composed|arranged|producer|written)\\s*(by)?\\s*[:：].*"
    );
    private final LrcLibClient.HttpGetter http;
    private static final Pattern YRC_LINE = Pattern.compile("^\\[(\\d+),(\\d+)\\](.*)$");
    private static final Pattern YRC_WORD = Pattern.compile("\\((\\d+),(\\d+),-?\\d+\\)");

    NeteaseClient(LrcLibClient.HttpGetter http) {
        this.http = http;
    }

    Lyrics find(String title, String artist, long durationSec) {
        return this.find(title, artist, durationSec, 8.0);
    }

    Lyrics find(String title, String artist, long durationSec, double toleranceSec) {
        try {
            List<String> titles = SongMatch.titleVariants(title);
            List<String> artists = SongMatch.artistVariants(artist);
            if (titles.isEmpty()) {
                return Lyrics.EMPTY;
            }

            String first = artists.isEmpty() ? "" : (artists.size() > 1 ? artists.get(1) : artists.get(0));
            String query = (titles.get(titles.size() > 1 ? 1 : 0) + " " + first).strip();
            long bestId = this.bestSongId(query, titles, artists, durationSec, toleranceSec);
            if (bestId < 0L) {
                return Lyrics.EMPTY;
            }

            LrcLibClient.HttpResult l = this.http.get("https://music.163.com/api/song/lyric?lv=1&kv=1&tv=-1&id=" + bestId);
            if (l.status() != 200) {
                return Lyrics.EMPTY;
            }

            JsonObject root = JsonParser.parseString(l.body()).getAsJsonObject();
            JsonElement lrc = root.get("lrc");
            if (lrc != null && lrc.isJsonObject() && lrc.getAsJsonObject().has("lyric") && !lrc.getAsJsonObject().get("lyric").isJsonNull()) {
                StringBuilder cleaned = new StringBuilder();
                int n = 0;

                for (String line : lrc.getAsJsonObject().get("lyric").getAsString().split("\\r?\\n")) {
                    String body = line.replaceFirst("^(\\[[^\\]]*\\])+", "");
                    if (!CREDIT_LINE.matcher(body).matches()) {
                        cleaned.append(line).append('\n');
                        if (!body.isBlank()) {
                            n++;
                        }
                    }
                }

                return n < 6 ? Lyrics.EMPTY : LrcParser.parse(cleaned.toString());
            } else {
                return Lyrics.EMPTY;
            }
        } catch (Exception e) {
            return Lyrics.EMPTY;
        }
    }

    private long bestSongId(String query, List<String> titles, List<String> artists, long durationSec, double toleranceSec) throws Exception {
        LrcLibClient.HttpResult r = this.http.get("https://music.163.com/api/search/get?type=1&limit=8&s=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
        if (r.status() != 200) {
            return -1L;
        }

        JsonElement result = JsonParser.parseString(r.body()).getAsJsonObject().get("result");
        if (result != null && result.isJsonObject() && result.getAsJsonObject().has("songs")) {
            JsonArray songs = result.getAsJsonObject().getAsJsonArray("songs");
            long bestId = -1L;
            double bestScore = -1.0;

            for (JsonElement e : songs) {
                JsonObject s = e.getAsJsonObject();
                StringBuilder credit = new StringBuilder();

                for (JsonElement a : s.getAsJsonArray("artists")) {
                    credit.append(a.getAsJsonObject().get("name").getAsString()).append(", ");
                }

                double t = SongMatch.bestTitle(titles, s.get("name").getAsString());
                double a = SongMatch.bestArtist(artists, credit.toString());
                double dur = s.has("duration") ? s.get("duration").getAsDouble() / 1000.0 : 0.0;
                double diff = durationSec > 0L && dur > 0.0 ? Math.abs(dur - durationSec) : 0.0;
                if (SongMatch.acceptable(t, a) && (durationSec <= 0L || !(dur > 0.0) || !(diff > toleranceSec))) {
                    double score = SongMatch.score(t, a, diff, durationSec > 0L && dur > 0.0);
                    if (score > bestScore) {
                        bestScore = score;
                        bestId = s.get("id").getAsLong();
                    }
                }
            }

            return bestId < 0L ? -1L : bestId;
        } else {
            return -1L;
        }
    }

    Lyrics wordTimed(String title, String artist, long durationSec) {
        return this.wordTimed(title, artist, durationSec, 8.0);
    }

    Lyrics wordTimed(String title, String artist, long durationSec, double toleranceSec) {
        try {
            List<String> titles = SongMatch.titleVariants(title);
            List<String> artists = SongMatch.artistVariants(artist);
            if (titles.isEmpty()) {
                return Lyrics.EMPTY;
            }

            String first = artists.isEmpty() ? "" : (artists.size() > 1 ? artists.get(1) : artists.get(0));
            String query = (titles.get(titles.size() > 1 ? 1 : 0) + " " + first).strip();
            long id = this.bestSongId(query, titles, artists, durationSec, toleranceSec);
            if (id < 0L) {
                return Lyrics.EMPTY;
            }

            LrcLibClient.HttpResult l = this.http.get("https://music.163.com/api/song/lyric/v1?id=" + id + "&lv=-1&kv=-1&tv=-1&rv=-1&yv=-1&ytv=-1&yrv=-1");
            if (l.status() != 200) {
                return Lyrics.EMPTY;
            }

            JsonElement yrc = JsonParser.parseString(l.body()).getAsJsonObject().get("yrc");
            return yrc != null && yrc.isJsonObject() && yrc.getAsJsonObject().has("lyric") && !yrc.getAsJsonObject().get("lyric").isJsonNull()
                ? parseYrc(yrc.getAsJsonObject().get("lyric").getAsString())
                : Lyrics.EMPTY;
        } catch (Exception e) {
            return Lyrics.EMPTY;
        }
    }

    static Lyrics parseYrc(String yrc) {
        List<Lyrics.Line> lines = new ArrayList<>();
        long previousEnd = -1L;

        for (String raw : yrc.split("\\r?\\n")) {
            Matcher m = YRC_LINE.matcher(raw.strip());
            if (m.matches()) {
                long lineStart = Long.parseLong(m.group(1));
                long lineEnd = lineStart + Long.parseLong(m.group(2));
                String body = m.group(3);
                StringBuilder text = new StringBuilder();
                List<long[]> times = new ArrayList<>();
                Matcher w = YRC_WORD.matcher(body);
                List<int[]> marks = new ArrayList<>();

                while (w.find()) {
                    marks.add(new int[]{w.start(), w.end()});
                }

                for (int i = 0; i < marks.size(); i++) {
                    Matcher one = YRC_WORD.matcher(body.substring(marks.get(i)[0], marks.get(i)[1]));
                    if (one.matches()) {
                        long start = Long.parseLong(one.group(1));
                        long length = Long.parseLong(one.group(2));
                        String token = body.substring(marks.get(i)[1], i + 1 < marks.size() ? marks.get(i + 1)[0] : body.length());
                        if (!token.isEmpty()) {
                            if (text.length() > 0
                                && Character.isLetter(text.charAt(text.length() - 1))
                                && Character.isLetter(token.charAt(0))
                                && lastWordLength(text) >= 2
                                && letters(token) >= 2) {
                                text.append(' ');
                                times.add(new long[]{start, start, 0L});
                            }

                            int visible = 0;

                            for (int c = 0; c < token.length(); c++) {
                                if (!Character.isWhitespace(token.charAt(c))) {
                                    visible++;
                                }
                            }

                            int seen = 0;

                            for (int c = 0; c < token.length(); c++) {
                                text.append(token.charAt(c));
                                if (!Character.isWhitespace(token.charAt(c)) && visible != 0) {
                                    long edge = (seen == 0 ? 1 : 0) | (seen == visible - 1 ? 2 : 0);
                                    times.add(new long[]{start + length * seen / visible, start + length * (seen + 1) / visible, edge});
                                    seen++;
                                } else {
                                    long at = start + (seen == 0 ? 0L : length);
                                    times.add(new long[]{at, at, 0L});
                                }
                            }
                        }
                    }
                }

                String clean = text.toString();
                if (!clean.isBlank() && !CREDIT_LINE.matcher(clean).matches()) {
                    List<String> words = new ArrayList<>();
                    List<Long> starts = new ArrayList<>();
                    List<Long> ends = new ArrayList<>();
                    List<Boolean> reals = new ArrayList<>();
                    int i = 0;

                    while (i < clean.length()) {
                        if (Character.isWhitespace(clean.charAt(i))) {
                            i++;
                        } else {
                            int j = i;

                            while (j < clean.length() && !Character.isWhitespace(clean.charAt(j))) {
                                j++;
                            }

                            words.add(clean.substring(i, j));
                            starts.add(times.get(i)[0]);
                            ends.add(times.get(j - 1)[1]);
                            reals.add((times.get(i)[2] & 1L) != 0L && (times.get(j - 1)[2] & 2L) != 0L);
                            i = j;
                        }
                    }

                    if (previousEnd >= 0L && lineStart - previousEnd > 3000L) {
                        lines.add(new Lyrics.Line(previousEnd + 600L, ""));
                    }

                    long[] ws = new long[words.size()];
                    long[] we = new long[words.size()];
                    boolean[] wr = new boolean[words.size()];
                    boolean allReal = true;

                    for (int k = 0; k < ws.length; k++) {
                        ws[k] = starts.get(k);
                        we[k] = ends.get(k);
                        wr[k] = reals.get(k);
                        allReal &= wr[k];
                    }

                    lines.add(new Lyrics.Line(lineStart, String.join(" ", words), ws, we, allReal ? null : wr));
                    previousEnd = lineEnd;
                }
            }
        }

        if (lines.stream().filter(l -> !l.isBlank()).count() < 6L) {
            return Lyrics.EMPTY;
        }

        lines.sort(Comparator.comparingLong(Lyrics.Line::timeMs));
        return new Lyrics(lines, false);
    }

    private static int lastWordLength(CharSequence text) {
        int n = 0;

        for (int i = text.length() - 1; i >= 0 && !Character.isWhitespace(text.charAt(i)); i--) {
            n++;
        }

        return n;
    }

    private static int letters(String token) {
        int n = 0;

        for (int i = 0; i < token.length() && !Character.isWhitespace(token.charAt(i)); i++) {
            n++;
        }

        return n;
    }
}
