package io.github.m4ssivee.lyrica.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

public final class LyricsCache {
    public static final int FORMAT = 3;
    private final Path dir;

    public LyricsCache(Path dir) {
        this.dir = dir;
    }

    public Optional<Lyrics> load(String key) {
        Path file = this.fileFor(key);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }

        touch(file);

        try {
            JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("format") && o.get("format").getAsInt() == 3) {
                if (o.has("instrumental") && o.get("instrumental").getAsBoolean()) {
                    return Optional.of(Lyrics.INSTRUMENTAL);
                }

                List<Lyrics.Line> lines = new ArrayList<>();

                for (JsonElement e : o.getAsJsonArray("lines")) {
                    JsonObject l = e.getAsJsonObject();
                    long[] ws = null;
                    long[] we = null;
                    if (l.has("ws") && l.has("we")) {
                        JsonArray a = l.getAsJsonArray("ws");
                        JsonArray b = l.getAsJsonArray("we");
                        ws = new long[a.size()];
                        we = new long[b.size()];

                        for (int i = 0; i < ws.length; i++) {
                            ws[i] = a.get(i).getAsLong();
                        }

                        for (int i = 0; i < we.length; i++) {
                            we[i] = b.get(i).getAsLong();
                        }
                    }

                    boolean[] wr = null;
                    if (l.has("wr")) {
                        JsonArray r = l.getAsJsonArray("wr");
                        wr = new boolean[r.size()];

                        for (int i = 0; i < wr.length; i++) {
                            wr[i] = r.get(i).getAsBoolean();
                        }
                    }

                    lines.add(new Lyrics.Line(l.get("t").getAsLong(), l.get("x").getAsString(), ws, we, wr));
                }

                return lines.isEmpty() ? Optional.empty() : Optional.of(new Lyrics(lines, false));
            } else {
                return Optional.empty();
            }
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    public void store(String key, Lyrics lyrics) {
        try {
            Files.createDirectories(this.dir);
            JsonObject o = new JsonObject();
            o.addProperty("format", 3);
            o.addProperty("instrumental", lyrics.isInstrumental());
            JsonArray array = new JsonArray();

            for (Lyrics.Line line : lyrics.lines()) {
                JsonObject l = new JsonObject();
                l.addProperty("t", line.timeMs());
                l.addProperty("x", line.text());
                if (line.hasWordTiming()) {
                    JsonArray a = new JsonArray();
                    JsonArray b = new JsonArray();

                    for (long v : line.wordStartMs()) {
                        a.add(v);
                    }

                    for (long v : line.wordEndMs()) {
                        b.add(v);
                    }

                    l.add("ws", a);
                    l.add("we", b);
                    if (line.wordEndReal() != null) {
                        JsonArray r = new JsonArray();

                        for (boolean v : line.wordEndReal()) {
                            r.add(v);
                        }

                        l.add("wr", r);
                    }
                }

                array.add(l);
            }

            o.add("lines", array);
            Path tmp = this.dir.resolve(fileName(key) + ".tmp");
            Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, this.fileFor(key), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    /** Deletes entries not read or written for keepMs; reading an entry keeps it. */
    public int prune(long keepMs, long nowMs) {
        int n = 0;
        if (!Files.isDirectory(this.dir)) {
            return 0;
        }
        try (java.util.stream.Stream<Path> files = Files.list(this.dir)) {
            for (Path f : (Iterable<Path>)files::iterator) {
                try {
                    String name = f.getFileName().toString();
                    if ((name.endsWith(".json") || name.endsWith(".tmp")) && Files.getLastModifiedTime(f).toMillis() < nowMs - keepMs) {
                        Files.deleteIfExists(f);
                        n++;
                    }
                } catch (IOException ignored) {
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return n;
    }

    private static void touch(Path file) {
        try {
            Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis()));
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private Path fileFor(String key) {
        return this.dir.resolve(fileName(key));
    }

    private static String fileName(String key) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash) + ".json";
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
