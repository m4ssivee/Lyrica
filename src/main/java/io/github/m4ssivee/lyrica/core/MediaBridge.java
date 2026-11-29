package io.github.m4ssivee.lyrica.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class MediaBridge implements AutoCloseable {
    private static final int MAX_QUICK_FAILURES = 5;
    private static final long QUICK_FAILURE_MS = 8000L;
    static volatile long backoffUnitMs = 500L;
    private final Path workDir;
    private final String scriptName;
    private volatile String logName = "bridge.log";
    private final Supplier<byte[]> scriptSupplier;
    private final Function<MediaBridge.Paths, List<String>> commandFactory;
    private final LongSupplier clock;
    private final NowPlayingTracker tracker = new NowPlayingTracker();
    private volatile NowPlaying latest = NowPlaying.NONE;
    private volatile MediaBridge.Status status = MediaBridge.Status.STOPPED;
    private volatile String failure = "";
    private volatile String lastLine = "";
    private volatile List<PlayerSession> sessions = List.of();
    private volatile int sessionsVersion;
    private volatile String source = "auto";
    private volatile Process process;
    private volatile Thread reader;
    private volatile boolean closing;
    private MediaBridge.Paths paths;
    private static final long PID = ProcessHandle.current().pid();
    private static final long COVER_KEEP_MS = 30L * 24L * 3600L * 1000L;
    private final BridgeHealth health = new BridgeHealth();
    private final RestartBackoff backoff = new RestartBackoff();
    private volatile int generation;
    private volatile boolean anyLine;
    private volatile boolean answered;
    private boolean hooked;

    public MediaBridge(Path workDir, Supplier<byte[]> scriptSupplier, Function<MediaBridge.Paths, List<String>> commandFactory, LongSupplier clock) {
        this(workDir, "media_bridge.ps1", scriptSupplier, commandFactory, clock);
    }

    private MediaBridge(
        Path workDir, String scriptName, Supplier<byte[]> scriptSupplier, Function<MediaBridge.Paths, List<String>> commandFactory, LongSupplier clock
    ) {
        this.workDir = workDir;
        this.scriptName = scriptName;
        this.scriptSupplier = scriptSupplier;
        this.commandFactory = commandFactory;
        this.clock = clock;
    }

    public static MediaBridge forGame(Path workDir) {
        String fake = System.getProperty("lyrica.fakeBridge");
        if (fake != null && !fake.isBlank() && Boolean.getBoolean("lyrica.dev")) {
            return new MediaBridge(
                workDir, "fake_bridge.txt", () -> new byte[0], p -> List.of("/bin/bash", fake, p.sourceFile().toString()), System::currentTimeMillis
            );
        } else if (isMac()) {
            return new MediaBridge(
                workDir,
                "media_bridge.sh",
                () -> bundledResource("media_bridge.sh"),
                p -> List.of("/bin/bash", p.script().toString(), p.commandFile().toString(), p.thumbDir().toString(), p.sourceFile().toString()),
                System::currentTimeMillis
            );
        } else if (!isWindows()) {
            MediaBridge unsupported = new MediaBridge(workDir, () -> new byte[0], p -> List.of(), System::currentTimeMillis);
            unsupported.status = MediaBridge.Status.UNSUPPORTED;
            return unsupported;
        } else {
            return new MediaBridge(workDir, () -> bundledResource("media_bridge.ps1"), MediaBridge::powershellCommand, System::currentTimeMillis);
        }
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    public static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    private static byte[] bundledResource(String name) {
        try (InputStream in = MediaBridge.class.getResourceAsStream("/assets/lyrica/" + name)) {
            if (in == null) {
                throw new IllegalStateException(name + " is missing from the mod jar");
            } else {
                return in.readAllBytes();
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String withSuffix(String name, String suffix) {
        int dot = name.lastIndexOf(46);
        return !suffix.isEmpty() && dot >= 0 ? name.substring(0, dot) + suffix + name.substring(dot) : name + suffix;
    }

    private static List<String> powershellCommand(MediaBridge.Paths p) {
        return List.of(
            "powershell.exe",
            "-NoProfile",
            "-NonInteractive",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            p.script().toString(),
            "-CommandFile",
            p.commandFile().toString(),
            "-ThumbDir",
            p.thumbDir().toString(),
            "-SourceFile",
            p.sourceFile().toString(),
            "-ParentPid",
            String.valueOf(ProcessHandle.current().pid())
        );
    }

    /** The bridge's output as text: always UTF-8 (the scripts set their output encoding to UTF-8). */
    static BufferedReader reader(InputStream in) {
        return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    public synchronized void start() {
        if (this.status != MediaBridge.Status.UNSUPPORTED && this.reader == null) {
            try {
                Files.createDirectories(this.workDir);
                this.paths = MediaBridge.Paths.forInstance(this.workDir, this.scriptName, PID);
                Files.createDirectories(this.paths.thumbDir());
                cleanStale(this.workDir);
                pruneOld(this.paths.thumbDir(), COVER_KEEP_MS);
                this.logName = this.paths.log().getFileName().toString();
                Files.deleteIfExists(this.paths.log());
                Files.deleteIfExists(this.paths.commandFile());
                Files.write(this.paths.script(), this.scriptSupplier.get());
                writeSource(this.paths, this.source);
            } catch (IOException | RuntimeException e) {
                this.fail("Could not prepare the media helper: " + e.getMessage());
                return;
            }

            this.closing = false;
            this.status = MediaBridge.Status.STOPPED;
            this.launch();
            if (!this.hooked) {
                this.hooked = true;
                try {
                    Runtime.getRuntime().addShutdownHook(new Thread(() -> killTree(this.process), "Lyrica-MediaBridge-exit"));
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    private void launch() {
        int gen = ++this.generation;
        this.reader = new Thread(() -> this.guarded(gen), "Lyrica-MediaBridge");
        this.reader.setDaemon(true);
        this.reader.start();
        Thread dog = new Thread(() -> this.watch(gen), "Lyrica-MediaBridge-watch");
        dog.setDaemon(true);
        dog.start();
    }

    private boolean live(int gen) {
        return !this.closing && gen == this.generation;
    }

    /** A reader thread that dies is restarted (3 times at most, with back-off) instead of leaving a dead bridge. */
    private void guarded(int gen) {
        try {
            this.run(gen);
        } catch (Throwable t) {
            System.err.println("[Lyrica] media bridge reader died: " + t);
            t.printStackTrace();
            killTree(this.process);
            if (gen != this.generation) {
                return;
            }

            this.status = MediaBridge.Status.STOPPED;
            this.latest = NowPlaying.NONE;
            long delay = this.backoff.next(this.clock.getAsLong());
            if (delay < 0L || this.closing) {
                this.fail("The media helper stopped: " + t);
                return;
            }

            Thread again = new Thread(() -> {
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    return;
                }

                synchronized (this) {
                    if (gen == this.generation && !this.closing) {
                        this.launch();
                    }
                }
            }, "Lyrica-MediaBridge-restart");
            again.setDaemon(true);
            again.start();
        }
    }

    /** Silence for 10 s means the helper hangs: kill it, so the reader starts a new one. */
    private void watch(int gen) {
        while (this.live(gen)) {
            try {
                Thread.sleep(500L);
            } catch (InterruptedException e) {
                return;
            }

            if (this.live(gen) && this.status == MediaBridge.Status.RUNNING && this.health.restartDue(this.clock.getAsLong())) {
                System.err.println("[Lyrica] media bridge is silent, restarting it");
                this.health.started(this.clock.getAsLong());
                killTree(this.process);
            }
        }
    }

    private void handle(String line) {
        BridgeParser.Kind kind = BridgeParser.kind(line);
        long now = this.clock.getAsLong();
        this.health.line(kind, now);
        if (kind == BridgeParser.Kind.OTHER) {
            return;
        }

        this.anyLine = true;
        if (kind == BridgeParser.Kind.SESSIONS) {
            this.answered = true;
            List<PlayerSession> list = BridgeParser.parseSessions(line);
            if (list != null && !list.equals(this.sessions)) {
                this.sessions = list;
                this.sessionsVersion++;
            }
        } else {
            this.lastLine = line;
            if (kind == BridgeParser.Kind.NONE) {
                this.answered = true;
            }

            NowPlaying np = kind == BridgeParser.Kind.ERROR ? null : BridgeParser.parse(line);
            if (np != null) {
                this.latest = this.tracker.accept(np, now);
            }
        }
    }

    private void run(int gen) {
        int quickFailures = 0;

        while (this.live(gen)) {
            long startedAt = this.clock.getAsLong();

            try {
                ProcessBuilder pb = new ProcessBuilder(this.commandFactory.apply(this.paths));
                pb.redirectError(Redirect.appendTo(this.workDir.resolve(this.logName).toFile()));
                Process p = pb.start();
                this.process = p;
                this.health.started(startedAt);
                if (gen == this.generation) {
                    this.status = MediaBridge.Status.RUNNING;
                }

                try (BufferedReader in = reader(p.getInputStream())) {
                    String line;
                    while (this.live(gen) && (line = in.readLine()) != null) {
                        try {
                            this.handle(line);
                        } catch (RuntimeException bad) {
                            // one odd line must not stop the bridge
                        }
                    }
                } finally {
                    killTree(p);
                }
            } catch (IOException e) {
                this.failure = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }

            if (gen != this.generation) {
                return;
            }

            this.latest = NowPlaying.NONE;
            if (!this.sessions.isEmpty()) {
                this.sessions = List.of();
                this.sessionsVersion++;
            }

            if (this.closing) {
                break;
            }

            quickFailures = this.clock.getAsLong() - startedAt < 8000L ? quickFailures + 1 : 0;
            if (quickFailures >= 5) {
                this.fail(this.failure.isEmpty() ? "The media helper keeps exiting" : this.failure);
                return;
            }

            try {
                Thread.sleep(Math.min(10L * backoffUnitMs, backoffUnitMs * (1L << quickFailures)));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        if (gen == this.generation) {
            this.status = MediaBridge.Status.STOPPED;
        }
    }

    /** Stops the helper and everything it started (osascript, curl, ...). */
    static void killTree(Process p) {
        if (p != null) {
            try {
                p.descendants().forEach(ProcessHandle::destroyForcibly);
            } catch (RuntimeException ignored) {
            }

            p.destroyForcibly();
        }
    }

    /** Files left by game instances that are gone. */
    private static void cleanStale(Path dir) {
        try (java.util.stream.Stream<Path> files = Files.list(dir)) {
            files.filter(Files::isRegularFile).forEach(f -> {
                long owner = MediaBridge.Paths.ownerPid(f.getFileName().toString());
                if (owner > 0L && owner != PID && !ProcessHandle.of(owner).map(ProcessHandle::isAlive).orElse(false)) {
                    try {
                        Files.deleteIfExists(f);
                    } catch (IOException ignored) {
                    }
                }
            });
        } catch (IOException | RuntimeException ignored) {
        }
    }

    /** Deletes files in dir not changed for keepMs (old covers). */
    static void pruneOld(Path dir, long keepMs) {
        long cut = System.currentTimeMillis() - keepMs;
        try (java.util.stream.Stream<Path> files = Files.list(dir)) {
            files.filter(Files::isRegularFile).forEach(f -> {
                try {
                    if (Files.getLastModifiedTime(f).toMillis() < cut) {
                        Files.deleteIfExists(f);
                    }
                } catch (IOException ignored) {
                }
            });
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private void fail(String message) {
        this.failure = message;
        this.status = MediaBridge.Status.FAILED;
    }

    public NowPlaying latest() {
        // Error lines for 3 s, or a silent helper, no longer back the last track
        return this.status == MediaBridge.Status.RUNNING && this.health.clearTrack(this.clock.getAsLong()) ? NowPlaying.NONE : this.latest;
    }

    /** True once the helper has printed anything readable since it started. */
    public boolean anyLine() {
        return this.anyLine;
    }

    /** True once the helper has answered with a session list or "no player". */
    public boolean answered() {
        return this.answered;
    }

    public List<PlayerSession> sessions() {
        return this.sessions;
    }

    public int sessionsVersion() {
        return this.sessionsVersion;
    }

    public void setSource(String app) {
        String v = app != null && !app.isBlank() ? app.strip() : "auto";
        if (!v.equals(this.source)) {
            this.source = v;
            MediaBridge.Paths p = this.paths;
            if (p != null) {
                writeSource(p, v);
            }
        }
    }

    public String source() {
        return this.source;
    }

    private static void writeSource(MediaBridge.Paths p, String value) {
        try {
            Path tmp = p.sourceFile().resolveSibling(p.sourceFile().getFileName() + ".tmp");
            Files.writeString(tmp, value, StandardCharsets.UTF_8);
            Files.move(tmp, p.sourceFile(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    public MediaBridge.Status status() {
        return this.status;
    }

    public String diagnostic() {
        return this.status == MediaBridge.Status.FAILED ? "failed: " + this.failure : BridgeParser.describe(this.lastLine);
    }

    public String failure() {
        return this.failure;
    }

    public void send(String command) {
        MediaBridge.Paths p = this.paths;
        if (p != null && this.status == MediaBridge.Status.RUNNING) {
            try {
                Files.writeString(
                    p.commandFile(), command + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND
                );
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public synchronized void close() {
        this.closing = true;
        this.generation++;
        MediaBridge.Paths p = this.paths;
        if (p != null && this.process != null && this.process.isAlive()) {
            // the Windows helper also watches its command file for this
            try {
                Files.writeString(p.commandFile(), "quit" + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ignored) {
            }
        }

        killTree(this.process);
        this.process = null;
        Thread t = this.reader;
        if (t != null) {
            t.interrupt();
        }

        this.reader = null;
        this.anyLine = false;
        this.answered = false;
        if (this.status == MediaBridge.Status.RUNNING) {
            this.status = MediaBridge.Status.STOPPED;
        }

        this.latest = NowPlaying.NONE;
        if (!this.sessions.isEmpty()) {
            this.sessions = List.of();
            this.sessionsVersion++;
        }
    }

    /** Whether a helper thread is up (running or retrying). */
    public boolean started() {
        return this.reader != null;
    }

    public record Paths(Path script, Path commandFile, Path thumbDir, Path sourceFile, Path log) {
        private static final java.util.regex.Pattern OWNER = java.util.regex.Pattern.compile("-(\\d+)(\\.[A-Za-z0-9]+)+$");

        /** Every file of one game instance carries its process id, so two games never share them. */
        public static MediaBridge.Paths forInstance(Path dir, String scriptName, long pid) {
            String suffix = "-" + pid;
            return new MediaBridge.Paths(
                dir.resolve(withSuffix(scriptName, suffix)),
                dir.resolve("command" + suffix + ".txt"),
                dir.resolve("covers"),
                dir.resolve("source" + suffix + ".txt"),
                dir.resolve("bridge" + suffix + ".log")
            );
        }

        /** The game process id in a per-instance file name, or -1. */
        public static long ownerPid(String fileName) {
            java.util.regex.Matcher m = OWNER.matcher(fileName);
            if (!m.find()) {
                return -1L;
            }
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException e) {
                return -1L;
            }
        }
    }

    public enum Status {
        STOPPED,
        RUNNING,
        UNSUPPORTED,
        FAILED;
    }
}
