package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.core.LrcFiles;
import io.github.m4ssivee.lyrica.core.LrcLibClient;
import io.github.m4ssivee.lyrica.core.LrcParser;
import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.NowPlaying;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class LyricsPick {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private final Executor lyricWorkers;
    private final Executor studioWorker;
    private final LrcLibClient lrclib;
    private final Path lrcDir;
    private final Supplier<String> currentKey;
    private final Supplier<NowPlaying> currentTrack;
    private final Consumer<Lyrics> applied;
    private Lyrics chosen;
    private String pickKey = "";
    private long chosenId = -1L;
    private Session.Matches matches;
    private int matchRequest;
    private boolean lrcFolderOpened;

    LyricsPick(
        Executor lyricWorkers,
        Executor studioWorker,
        LrcLibClient lrclib,
        Path lrcDir,
        Supplier<String> currentKey,
        Supplier<NowPlaying> currentTrack,
        Consumer<Lyrics> applied
    ) {
        this.lyricWorkers = lyricWorkers;
        this.studioWorker = studioWorker;
        this.lrclib = lrclib;
        this.lrcDir = lrcDir;
        this.currentKey = currentKey;
        this.currentTrack = currentTrack;
        this.applied = applied;
    }

    void trackSeen(String key, String artist, String title) {
        if (!key.isEmpty() && !key.equals(this.pickKey)) {
            this.pickKey = key;
            this.chosen = null;
            this.chosenId = -1L;
            this.matches = null;
            this.lrcFolderOpened = false;
            this.findLrcFile(key, artist, title);
        }
    }

    Lyrics lyricsFor(String key) {
        return this.chosen != null && key.equals(this.pickKey) ? this.chosen : null;
    }

    Session.Matches matches() {
        return this.matches != null && this.matches.trackKey().equals(this.currentKey.get()) ? this.matches : null;
    }

    void findMatches(String query) {
        String key = this.currentKey.get();
        if (!key.isEmpty()) {
            int request = ++this.matchRequest;
            this.matches = new Session.Matches(key, true, List.of());
            this.studioWorker.execute(() -> {
                List<LrcLibClient.Candidate> found = List.copyOf(this.lrclib.candidatesFor(query));
                onClientThread(() -> {
                    if (request == this.matchRequest && key.equals(this.currentKey.get())) {
                        this.matches = new Session.Matches(key, false, found);
                    }
                });
            });
        }
    }

    long chosenId() {
        return this.chosen != null ? this.chosenId : -1L;
    }

    void useCandidate(long id) {
        String key = this.currentKey.get();
        if (!key.isEmpty()) {
            this.studioWorker.execute(() -> {
                LrcLibClient.Result r = this.lrclib.byId(id);
                LOGGER.info("Picked LRCLIB entry {}: {} {}", id, r.status(), r.message());

                Lyrics picked = switch (r.status()) {
                    case FOUND -> r.lyrics();
                    case INSTRUMENTAL -> Lyrics.INSTRUMENTAL;
                    default -> null;
                };
                if (picked != null) {
                    onClientThread(() -> this.choose(key, picked, id));
                }
            });
        }
    }

    private boolean lrclibPicked() {
        return this.chosen != null && this.chosenId != -1L;
    }

    void rescan() {
        String key = this.currentKey.get();
        if (!key.isEmpty() && !this.lrclibPicked()) {
            NowPlaying np = this.currentTrack.get();
            this.findLrcFile(key, np.artist(), np.title());
        }
    }

    void folderOpened() {
        this.lrcFolderOpened = true;
    }

    void windowRegainedFocus() {
        if (this.lrcFolderOpened) {
            this.rescan();
        }
    }

    private void findLrcFile(String key, String artist, String title) {
        this.lyricWorkers.execute(() -> {
            if (Files.isDirectory(this.lrcDir)) {
                try (Stream<Path> files = Files.list(this.lrcDir)) {
                    List<String> names = files.map(f -> f.getFileName().toString()).toList();
                    LrcFiles.find(names, artist, title).ifPresent(name -> this.readLrc(key, this.lrcDir.resolve(name)));
                } catch (IOException | RuntimeException e) {
                    LOGGER.warn("Could not list {}: {}", this.lrcDir, e.toString());
                }
            }
        });
    }

    private void readLrc(String key, Path file) {
        this.lyricWorkers.execute(() -> {
            try {
                Lyrics parsed = LrcParser.parse(LrcFiles.decode(Files.readAllBytes(file)));
                LOGGER.info("Lyrics file {}: {} lines", file.getFileName(), parsed.lines().size());
                if (!parsed.isEmpty()) {
                    onClientThread(() -> {
                        if (!this.lrclibPicked()) {
                            this.choose(key, parsed, -1L);
                        }
                    });
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Could not read {}: {}", file, e.toString());
            }
        });
    }

    private void choose(String key, Lyrics picked, long id) {
        if (key.equals(this.currentKey.get())) {
            this.chosen = picked;
            this.chosenId = id;
            this.applied.accept(picked);
        }
    }

    private static void onClientThread(Runnable r) {
        Minecraft.getInstance().execute(r);
    }
}
