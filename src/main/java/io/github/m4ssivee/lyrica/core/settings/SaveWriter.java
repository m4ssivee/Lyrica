package io.github.m4ssivee.lyrica.core.settings;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SaveWriter {
    private static final Logger LOG = LoggerFactory.getLogger("lyrica");
    private final SettingsStore store;
    private final SongOffsets offsets;
    private final ExecutorService thread = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Lyrica-Save");
        t.setDaemon(true);
        return t;
    });

    public SaveWriter(SettingsStore store, SongOffsets offsets) {
        this.store = store;
        this.offsets = offsets;
    }

    public void saveSettings(Settings copy) {
        this.execute(() -> this.store.save(copy));
    }

    public void setOffset(String trackKey, int ms) {
        this.offsets.put(trackKey, ms);
        this.execute(this.offsets::save);
    }

    void execute(Runnable task) {
        try {
            this.thread.execute(task);
        } catch (RejectedExecutionException e) {
            LOG.debug("Save after shutdown ignored");
        }
    }

    public void close(Settings last) {
        this.thread.shutdown();

        try {
            if (!this.thread.awaitTermination(5L, TimeUnit.SECONDS)) {
                LOG.warn("Settings writes did not finish in time");
                this.thread.shutdownNow();
                this.thread.awaitTermination(1L, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (last != null) {
            this.store.save(last);
        }

        this.offsets.save();
    }
}
