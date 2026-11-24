package io.github.m4ssivee.lyrica.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;

public final class OnlineCover {
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NORMAL).build();

    private OnlineCover() {
    }

    public static String searchUrl(String title, String artist) {
        String term = (artist + " " + title).trim();
        return "https://itunes.apple.com/search?media=music&entity=song&limit=8&term=" + URLEncoder.encode(term, StandardCharsets.UTF_8);
    }

    public static String pickArtworkUrl(String json, String title, String artist) {
        try {
            JsonElement root = JsonParser.parseString(json);
            if (root.isJsonObject() && root.getAsJsonObject().has("results")) {
                JsonArray results = root.getAsJsonObject().getAsJsonArray("results");
                String wantTitle = norm(title);
                String wantArtist = norm(firstArtist(artist));
                String fallback = null;

                for (JsonElement e : results) {
                    JsonObject o = e.getAsJsonObject();
                    String art = o.has("artworkUrl100") ? o.get("artworkUrl100").getAsString() : null;
                    if (art != null) {
                        String name = norm(o.has("trackName") ? o.get("trackName").getAsString() : "");
                        String by = norm(o.has("artistName") ? o.get("artistName").getAsString() : "");
                        boolean titleOk = !wantTitle.isEmpty() && (name.equals(wantTitle) || name.startsWith(wantTitle) || wantTitle.startsWith(name));
                        boolean artistOk = wantArtist.isEmpty() || by.contains(wantArtist) || wantArtist.contains(by);
                        if (titleOk && artistOk) {
                            return upgrade(art);
                        }

                        if (fallback == null && artistOk) {
                            fallback = art;
                        }
                    }
                }

                return fallback == null ? null : upgrade(fallback);
            } else {
                return null;
            }
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static String upgrade(String url) {
        return url.replaceAll("/\\d+x\\d+(bb)?\\.(jpg|png)$", "/600x600bb.$2");
    }

    private static String firstArtist(String artist) {
        String a = artist == null ? "" : artist;
        String[] parts = a.split("(?i)\\s*(,|&|;| feat\\.? | ft\\.? | x )\\s*", 2);
        return parts.length == 0 ? "" : parts[0];
    }

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("\\(.*?\\)|\\[.*?]", " ").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    public static String pickDeezerUrl(String json) {
        try {
            for (JsonElement e : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("data")) {
                JsonObject album = e.getAsJsonObject().getAsJsonObject("album");

                for (String key : new String[]{"cover_xl", "cover_big", "cover_medium"}) {
                    if (album != null && album.has(key) && !album.get(key).getAsString().isEmpty()) {
                        return album.get(key).getAsString();
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }

        return null;
    }

    private static String get(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10L)).header("Accept", "application/json").GET().build();
        HttpResponse<String> answer = CLIENT.send(request, BodyHandlers.ofString());
        return answer.statusCode() == 200 ? answer.body() : null;
    }

    public static boolean download(String title, String artist, Path target) {
        try {
            String url = null;

            try {
                String body = get(searchUrl(title, artist));
                url = body == null ? null : pickArtworkUrl(body, title, artist);
            } catch (IOException | RuntimeException ignored) {
            }

            if (url == null) {
                try {
                    String q = URLEncoder.encode((artist + " " + title).trim(), StandardCharsets.UTF_8);
                    String body = get("https://api.deezer.com/search?limit=5&q=" + q);
                    url = body == null ? null : pickDeezerUrl(body);
                } catch (IOException | RuntimeException ignored) {
                }
            }

            if (url == null) {
                return false;
            } else {
                HttpRequest image = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15L)).GET().build();
                HttpResponse<byte[]> data = CLIENT.send(image, BodyHandlers.ofByteArray());
                if (data.statusCode() == 200 && data.body().length >= 512) {
                    Files.createDirectories(target.getParent());
                    Path tmp = target.resolveSibling(target.getFileName() + ".part");
                    Files.write(tmp, data.body());
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                    return true;
                } else {
                    return false;
                }
            }
        } catch (IOException | RuntimeException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
