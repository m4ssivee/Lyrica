package io.github.m4ssivee.lyrica.core.settings;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.m4ssivee.lyrica.core.Utf16;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SongOffsets {
    private static final Logger LOG = LoggerFactory.getLogger("lyrica");
    private static final Gson GSON = new Gson();
    private static final Type MAP = (new TypeToken<Map<String, Integer>>() {}).getType();
    private static final int LIMIT = 5000;
    private final Path file;
    private final Map<String, Integer> offsets = new HashMap<>();

    public SongOffsets(Path file) {
        this.file = file;
        if (Files.isRegularFile(file)) {
            try {
                Map<String, Integer> read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), MAP);
                if (read != null) {
                    read.forEach((k, v) -> {
                        if (k != null && v != null && v != 0) {
                            this.offsets.put(k, Math.clamp(v.intValue(), -5000, 5000));
                        }
                    });
                }
            } catch (IOException | RuntimeException e) {
                LOG.warn("Could not read {}, starting with no offsets", file, e);
                this.offsets.clear();
            }
        }
    }

    public synchronized int get(String trackKey) {
        return this.offsets.getOrDefault(trackKey, 0);
    }

    public void set(String trackKey, int ms) {
        this.put(trackKey, ms);
        this.save();
    }

    public synchronized void put(String trackKey, int ms) {
        int v = Math.clamp(ms, -5000, 5000);
        if (v == 0) {
            this.offsets.remove(trackKey);
        } else {
            this.offsets.put(trackKey, v);
        }
    }

    public void save() {
        String json;
        synchronized (this) {
            json = Utf16.stripLoneSurrogates(GSON.toJson(new HashMap<>(this.offsets), MAP));
        }

        Path tmp = this.file.resolveSibling(this.file.getFileName() + ".tmp");

        try {
            Path parent = this.file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            Files.writeString(tmp, json, StandardCharsets.UTF_8);

            try {
                Files.move(tmp, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, this.file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not save song offsets", e);
        }
    }
}
