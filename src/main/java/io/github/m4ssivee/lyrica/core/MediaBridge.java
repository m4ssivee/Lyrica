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
    private Thread reader;
    private volatile boolean closing;
    private MediaBridge.Paths paths;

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

    public synchronized void start() {
        if (this.status != MediaBridge.Status.UNSUPPORTED && this.reader == null) {
            try {
                Files.createDirectories(this.workDir);
                Path thumbDir = this.workDir.resolve("covers");
                Files.createDirectories(thumbDir);
                String suffix = "";

                try {
                    Files.deleteIfExists(this.workDir.resolve("bridge.log"));
                    Files.write(this.workDir.resolve(this.scriptName), this.scriptSupplier.get());
                } catch (IOException locked) {
                    suffix = "-" + ProcessHandle.current().pid();
                    Files.write(this.workDir.resolve(withSuffix(this.scriptName, suffix)), this.scriptSupplier.get());
                }

                this.logName = withSuffix("bridge.log", suffix);
                this.paths = new MediaBridge.Paths(this.workDir.resolve(withSuffix(this.scriptName, suffix)), this.workDir.resolve("command.txt"), thumbDir);
                writeSource(this.paths, this.source);
            } catch (IOException | RuntimeException e) {
                this.fail("Could not prepare the media helper: " + e.getMessage());
                return;
            }

            this.closing = false;
            this.reader = new Thread(this::run, "Lyrica-MediaBridge");
            this.reader.setDaemon(true);
            this.reader.start();
        }
    }

    private void run() {
        int quickFailures = 0;

        while (!this.closing) {
            long startedAt = this.clock.getAsLong();

            try {
                ProcessBuilder pb = new ProcessBuilder(this.commandFactory.apply(this.paths));
                pb.redirectError(Redirect.appendTo(this.workDir.resolve(this.logName).toFile()));
                Process p = pb.start();
                this.process = p;
                this.status = MediaBridge.Status.RUNNING;

                String line;
                try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    while (!this.closing && (line = in.readLine()) != null) {
                        List<PlayerSession> list = BridgeParser.parseSessions(line);
                        if (list != null) {
                            if (!list.equals(this.sessions)) {
                                this.sessions = list;
                                this.sessionsVersion++;
                            }
                        } else {
                            this.lastLine = line;
                            NowPlaying np = BridgeParser.parse(line);
                            if (np != null) {
                                this.latest = this.tracker.accept(np, this.clock.getAsLong());
                            }
                        }
                    }
                }

                p.destroy();
            } catch (IOException e) {
                this.failure = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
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

        this.status = MediaBridge.Status.STOPPED;
    }

    private void fail(String message) {
        this.failure = message;
        this.status = MediaBridge.Status.FAILED;
    }

    public NowPlaying latest() {
        return this.latest;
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
            Path tmp = p.sourceFile().resolveSibling("source.tmp");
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
        Process p = this.process;
        if (p != null) {
            p.destroy();
        }

        Thread t = this.reader;
        if (t != null) {
            t.interrupt();
        }

        this.reader = null;
    }

    public record Paths(Path script, Path commandFile, Path thumbDir, Path sourceFile) {
        public Paths(Path script, Path commandFile, Path thumbDir) {
            this(script, commandFile, thumbDir, commandFile.resolveSibling("source.txt"));
        }
    }

    public enum Status {
        STOPPED,
        RUNNING,
        UNSUPPORTED,
        FAILED;
    }
}
