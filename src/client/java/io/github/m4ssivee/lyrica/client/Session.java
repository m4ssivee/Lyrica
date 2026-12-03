package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.clip.ClipUndo;
import io.github.m4ssivee.lyrica.core.JdkHttpGetter;
import io.github.m4ssivee.lyrica.core.LrcLibClient;
import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.LyricsCache;
import io.github.m4ssivee.lyrica.core.LyricsController;
import io.github.m4ssivee.lyrica.core.LyricsLoader;
import io.github.m4ssivee.lyrica.core.MediaBridge;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.welcome.WelcomeScreen;
import io.github.m4ssivee.lyrica.core.NowPlaying;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.PlayerSession;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.TapSync;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.settings.SaveWriter;
import io.github.m4ssivee.lyrica.core.settings.Scene;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.settings.Scenes;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.settings.SettingsStore;
import io.github.m4ssivee.lyrica.core.settings.SongOffsets;
import io.github.m4ssivee.lyrica.core.settings.UndoStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class Session {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static final long SAVE_DELAY_MS = 500L;
    /** One view per frame: rebuilt when at least 5 ms have passed. */
    private static final long VIEW_REUSE_NS = 5000000L;
    /** Out of the world with no Lyrica screen this long: the media helper is stopped. */
    private static final long BRIDGE_IDLE_MS = 3000L;
    private long bridgeIdleSinceMs = -1L;
    private boolean bridgeWanted = true;
    private final ExecutorService coverExecutor;
    private static Session instance;
    private static final long CACHE_KEEP_MS = 90L * 24L * 3600L * 1000L;
    private final ExecutorService executor;
    private final ExecutorService studioExecutor;
    private final SaveWriter saver;
    private final SettingsStore store;
    private final Settings settings;
    private final Scenes scenes;
    private final SongOffsets offsets;
    private final MediaBridge bridge;
    private final LyricsController controller;
    private final CoverArt cover;
    private final CoverSource coverSource;
    private final Path lrcDir;
    private final Path fontDir;
    private Look look;
    private SceneKind sceneKind;
    private final UndoStack undo = new UndoStack();
    private final ClipUndo clipUndo = new ClipUndo();
    private boolean gesture;
    private boolean gestureRecorded;
    private NowPlaying track = NowPlaying.NONE;
    private Lyrics lyrics;
    private boolean searching;
    private String offsetKey = "";
    private int offsetMs;
    private final LyricsPick pick;
    private PlaybackView view;
    private long viewBuiltNs;
    private long saveDueMs;

    private Session() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("lyrica2");
        AtomicInteger n = new AtomicInteger();
        this.executor = Executors.newFixedThreadPool(2, r -> daemon(r, "Lyrica-Worker-" + n.incrementAndGet()));
        this.studioExecutor = Executors.newSingleThreadExecutor(r -> daemon(r, "Lyrica-Studio"));
        // covers decode on their own thread, so a slow lyrics search never delays the new song's cover
        this.coverExecutor = Executors.newSingleThreadExecutor(r -> daemon(r, "Lyrica-Cover"));
        this.store = new SettingsStore(dir);
        this.settings = this.store.load();
        this.scenes = new Scenes(this.settings);
        this.refreshLook();
        this.offsets = new SongOffsets(dir.resolve("offsets.json"));
        this.saver = new SaveWriter(this.store, this.offsets);
        this.lrcDir = dir.resolve("lrc");
        this.fontDir = dir.resolve("fonts");
        this.bridge = MediaBridge.forGame(dir.resolve("bridge"));
        this.bridge.setSource(this.settings.playerSource);
        this.cover = new CoverArt(this.coverExecutor);
        this.coverSource = new CoverSource(this.coverExecutor, dir.resolve("covers"), this.cover::failedPath);
        this.pick = new LyricsPick(
            this.executor, this.studioExecutor, new LrcLibClient(new JdkHttpGetter()), this.lrcDir, () -> this.offsetKey, () -> this.track, picked -> {
                this.lyrics = picked;
                this.searching = false;
                this.view = null;
            }
        );
        LyricsCache cache = new LyricsCache(dir.resolve("cache"));
        this.executor.execute(() -> cache.prune(CACHE_KEEP_MS, System.currentTimeMillis()));
        LyricsLoader cached = new LyricsLoader.Cached(new LrcLibClient(new JdkHttpGetter()), cache, this.executor, System::currentTimeMillis);
        LyricsLoader loader = t -> cached.load(t).thenApply(result -> {
            LOGGER.info("Lyrics for '{}' by '{}': {} {}", t.title(), t.artist(), result.status(), result.message());
            return (LrcLibClient.Result)result;
        });
        this.controller = new LyricsController(loader, new LyricsController.Listener() {
            @Override
            public void trackChanged(NowPlaying np, long nowMs) {
            }

            @Override
            public void lineChanged(int index, String text, boolean forward, long nowMs) {
            }

            @Override
            public void gap(long nowMs) {
            }
        });
    }

    private static Thread daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        return t;
    }

    static Session start() {
        instance = new Session();
        instance.bridge.start();
        LOGGER.info("Media bridge status: {}", instance.bridge.status());
        return instance;
    }

    public static Session get() {
        return instance;
    }

    /** The media helper runs only while it is needed: in a world, or with a Lyrica screen open. */
    private void bridgeLife(Minecraft client) {
        boolean needed = client.level != null || Mc.screen() instanceof StudioScreen || WelcomeScreen.isOpen();
        long now = System.currentTimeMillis();
        if (needed) {
            this.bridgeIdleSinceMs = -1L;
            MediaBridge.Status st = this.bridge.status();
            boolean retry = !this.bridgeWanted || st != MediaBridge.Status.FAILED;
            if (!this.bridge.started() && st != MediaBridge.Status.UNSUPPORTED && retry) {
                this.bridge.start();
            }

            this.bridgeWanted = true;
        } else if (this.bridge.started() || this.bridgeWanted) {
            if (this.bridgeIdleSinceMs < 0L) {
                this.bridgeIdleSinceMs = now;
            } else if (now - this.bridgeIdleSinceMs >= BRIDGE_IDLE_MS) {
                this.bridgeIdleSinceMs = -1L;
                this.bridgeWanted = false;
                if (this.bridge.started()) {
                    LOGGER.info("Media bridge stopped: out of the world");
                    this.bridge.close();
                }
            }
        }
    }

    public boolean bridgeAnswered() {
        return this.bridge.answered();
    }

    void tick(Minecraft client) {
        this.bridgeLife(client);
        if (!Mc.overlayShown()) {
            long now = System.currentTimeMillis();
            NowPlaying np = this.bridge.latest();
            String key = np.hasTrack() ? np.trackKey() : "";
            if (!key.equals(this.offsetKey)) {
                this.offsetKey = key;
                this.offsetMs = key.isEmpty() ? 0 : this.offsets.get(key);
                this.pick.trackSeen(key, np.artist(), np.title());
            }

            this.controller.update(np, now, this.offsetMs);
            Lyrics picked = this.pick.lyricsFor(key);
            boolean loading = this.controller.state() == LyricsController.LoadState.LOADING && picked == null;
            this.track = np;
            this.searching = loading;
            this.lyrics = picked != null ? picked : (loading ? null : this.controller.lyrics());
            this.cover.update(this.coverSource.pathFor(np));
            if (this.saveDueMs != 0L && now >= this.saveDueMs) {
                this.flushSave();
            }
        }
    }

    public PlaybackView view() {
        long nanos = System.nanoTime();
        if (this.view == null || nanos - this.viewBuiltNs >= VIEW_REUSE_NS) {
            this.viewBuiltNs = nanos;
            Palette palette = this.track.hasTrack() ? this.cover.palette() : null;
            this.view = PlaybackView.of(this.track, this.lyrics, this.searching, System.currentTimeMillis(), this.offsetMs, palette);
        }

        return this.view;
    }

    public Scenes scenes() {
        return this.scenes;
    }

    public SceneKind sceneKind() {
        return this.sceneKind;
    }

    private void refreshLook() {
        this.look = this.scenes.activeLook();
        this.sceneKind = this.scenes.active().kind();
    }

    public Look look() {
        return this.look;
    }

    public SongOffsets offsets() {
        return this.offsets;
    }

    public MediaBridge.Status bridgeStatus() {
        return this.bridge.status();
    }

    public Identifier coverTexture() {
        return this.track.hasTrack() ? this.cover.texture() : null;
    }

    public String playerApp() {
        return this.track.hasTrack() && this.track.app() != null ? this.track.app() : "";
    }

    public int offsetMs() {
        return this.offsetMs;
    }

    public void nudgeOffset(int deltaMs) {
        this.setOffset(this.offsetMs + deltaMs);
    }

    private void setOffset(int value) {
        if (!this.offsetKey.isEmpty()) {
            this.offsetMs = Math.clamp(value, -5000, 5000);
            this.saver.setOffset(this.offsetKey, this.offsetMs);
        }
    }

    public void tapSync() {
        if (!this.offsetKey.isEmpty() && this.lyrics != null && !this.lyrics.isEmpty()) {
            long[] starts = this.lyrics.lines().stream().filter(l -> !l.isBlank()).mapToLong(Lyrics.Line::timeMs).toArray();
            int next = TapSync.offsetFor(this.track.positionAt(System.currentTimeMillis()), starts, this.offsetMs);
            if (next != this.offsetMs) {
                this.setOffset(next);
            }
        }
    }

    public boolean hasTrack() {
        return !this.offsetKey.isEmpty();
    }

    public List<PlayerSession> playerSessions() {
        return this.bridge.sessions();
    }

    public int playerSessionsVersion() {
        return this.bridge.sessionsVersion();
    }

    public String playerSource() {
        return this.settings.playerSource;
    }

    public void setPlayerSource(String app) {
        this.settings.playerSource = app;
        this.settings.clamp();
        this.bridge.setSource(this.settings.playerSource);
        this.save();
    }

    public boolean lyricsShown() {
        return this.settings.enabled;
    }

    public void toggleLyricsShown() {
        this.settings.enabled = !this.settings.enabled;
        this.save();
    }

    public Session.Matches matches() {
        return this.pick.matches();
    }

    public void findMatches(String query) {
        this.pick.findMatches(query);
    }

    public long chosenId() {
        return this.pick.chosenId();
    }

    public void useCandidate(long id) {
        this.pick.useCandidate(id);
    }

    public void rescanLrc() {
        this.pick.rescan();
    }

    public void openLrcFolder() {
        this.pick.folderOpened();
        this.openFolder(this.lrcDir);
    }

    public void studioRegainedFocus() {
        this.pick.windowRegainedFocus();
    }

    public Path lrcFolder() {
        return this.lrcDir;
    }

    public Path fontFolder() {
        return this.fontDir;
    }

    public void openFolder(Path dir) {
        this.studioExecutor.execute(() -> {
            try {
                Files.createDirectories(dir);
                Mc.openPath(dir);
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Could not open {}: {}", dir, e.toString());
            }
        });
    }

    public void activateScene(String id) {
        String before = this.scenes.active().id();
        this.scenes.activate(id);
        this.sceneChanged(before);
    }

    public void resetScene(String id) {
        if (this.scenes.active().id().equals(id)) {
            this.undo.record(this.look);
        }

        this.scenes.reset(id);
        this.refreshLook();
        this.save();
    }

    public Scene saveSceneAs(String name) {
        String before = this.scenes.active().id();
        Scene s = this.scenes.saveAs(name);
        this.sceneChanged(before);
        return s;
    }

    public void deleteScene(String id) {
        String before = this.scenes.active().id();
        this.scenes.delete(id);
        this.sceneChanged(before);
    }

    private void sceneChanged(String before) {
        this.refreshLook();
        if (!this.scenes.active().id().equals(before)) {
            this.undo.clear();
        }

        this.save();
    }

    public void beginGesture() {
        this.gesture = true;
        this.gestureRecorded = false;
    }

    public void endGesture() {
        this.gesture = false;
    }

    public void edit(Consumer<Look> change) {
        if (!this.gesture || !this.gestureRecorded) {
            this.undo.record(this.look);
            this.gestureRecorded = this.gesture;
        }

        change.accept(this.look);
        this.save();
    }

    public Settings settings() {
        return this.settings;
    }

    public void editClip(Consumer<Settings> change) {
        if (!this.gesture || !this.gestureRecorded) {
            this.clipUndo.record(this.settings, this.undo.size());
            this.gestureRecorded = this.gesture;
        }

        change.accept(this.settings);
        this.save();
    }

    public boolean canUndo() {
        return !this.undo.isEmpty() || this.clipUndo.any();
    }

    public boolean undo() {
        if (this.clipUndo.newerThanLooks(this.undo.size())) {
            this.clipUndo.undo(this.settings);
            this.save();
            return true;
        }

        Look before = this.undo.undo();
        if (before == null) {
            return false;
        }

        Scene active = this.scenes.active();
        if (active.builtIn()) {
            this.settings.looks.put(active.id(), before);
        } else {
            this.settings.custom.replaceAll(s -> s.id().equals(active.id()) ? new Scene(s.id(), s.name(), s.kind(), false, before) : s);
        }

        this.refreshLook();
        this.save();
        return true;
    }

    public void save() {
        this.saveDueMs = System.currentTimeMillis() + 500L;
    }

    private void flushSave() {
        this.saveDueMs = 0L;
        this.saver.saveSettings(this.settings.copy());
    }

    void shutdown() {
        try {
            this.bridge.close();
            this.cover.close();
        } finally {
            this.executor.shutdownNow();
            this.studioExecutor.shutdownNow();
            this.coverExecutor.shutdownNow();
            this.saver.close(this.settings.copy());
            this.saveDueMs = 0L;
        }
    }

    @Environment(EnvType.CLIENT)
    public record Matches(String trackKey, boolean loading, List<LrcLibClient.Candidate> items) {
    }
}
