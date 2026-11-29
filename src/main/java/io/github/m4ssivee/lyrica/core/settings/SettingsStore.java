package io.github.m4ssivee.lyrica.core.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.m4ssivee.lyrica.core.Utf16;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map.Entry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SettingsStore {
    private static final Logger LOG = LoggerFactory.getLogger("lyrica");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path dir;

    public SettingsStore(Path dir) {
        this.dir = dir;
    }

    private Path file() {
        return this.dir.resolve("settings.json");
    }

    public Settings load() {
        Path file = this.file();
        if (!Files.isRegularFile(file)) {
            return new Settings();
        }

        try {
            Settings s = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Settings.class);
            if (s == null) {
                throw new IllegalStateException("empty settings file");
            } else {
                return sanitize(s);
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not read {}, using defaults", file, e);
            this.quarantine(file);
            return new Settings();
        }
    }

    private void quarantine(Path file) {
        try {
            Files.move(file, this.dir.resolve("settings.json.bad"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.warn("Could not move the broken settings file aside", e);
        }
    }

    private static Settings sanitize(Settings s) {
        if (s.activeScene == null) {
            s.activeScene = "stage";
        }

        if (s.looks == null) {
            s.looks = new HashMap<>();
        }

        if (s.custom == null) {
            s.custom = new ArrayList<>();
        }

        Iterator<Entry<String, Look>> it = s.looks.entrySet().iterator();

        while (it.hasNext()) {
            Entry<String, Look> e = it.next();
            if (e.getKey() != null && e.getValue() != null) {
                e.getValue().clamp();
            } else {
                it.remove();
            }
        }

        // a kind this version does not know (after a downgrade or rename) keeps the scene, as a Stage
        s.custom.replaceAll(c -> c != null && c.kind() == null ? new Scene(c.id(), c.name(), SceneKind.STAGE, c.builtIn(), c.look()) : c);
        s.custom.removeIf(c -> c == null || c.id() == null || c.name() == null || c.kind() == null || c.look() == null);
        s.custom.forEach(c -> c.look().clamp());
        s.clamp();
        return s;
    }

    public void save(Settings s) {
        Path tmp = this.dir.resolve("settings.json.tmp");

        try {
            Files.createDirectories(this.dir);
            Files.writeString(tmp, Utf16.stripLoneSurrogates(GSON.toJson(s)), StandardCharsets.UTF_8);

            try {
                Files.move(tmp, this.file(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, this.file(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not save settings", e);
        }
    }
}
