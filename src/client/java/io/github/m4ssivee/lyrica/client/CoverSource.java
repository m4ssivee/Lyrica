package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.core.NowPlaying;
import io.github.m4ssivee.lyrica.core.OnlineCover;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class CoverSource {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private final Executor worker;
    private final Path coverDir;
    private final Supplier<String> failedPath;
    private volatile String onlineKey = "";
    private volatile String onlinePath = "";

    CoverSource(Executor worker, Path coverDir, Supplier<String> failedPath) {
        this.worker = worker;
        this.coverDir = coverDir;
        this.failedPath = failedPath;
    }

    String pathFor(NowPlaying np) {
        if (!np.hasTrack()) {
            this.onlineKey = "";
            this.onlinePath = "";
            return "";
        }

        String thumb = np.thumb();
        if (thumb != null && !thumb.isEmpty() && !thumb.equals(this.failedPath.get())) {
            return thumb;
        }

        String key = np.title() + "|" + np.artist();
        if (!key.equals(this.onlineKey)) {
            this.onlineKey = key;
            this.onlinePath = "";
            Path target = this.coverDir.resolve("online_" + Integer.toHexString(key.hashCode()) + ".img");
            this.worker.execute(() -> {
                boolean ok = Files.isRegularFile(target) || OnlineCover.download(np.title(), np.artist(), target);
                LOGGER.info("Online cover for '{}' by '{}': {}", np.title(), np.artist(), ok ? "found" : "not found");
                if (ok && key.equals(this.onlineKey)) {
                    this.onlinePath = target.toString();
                }
            });
        }

        return this.onlinePath;
    }
}
