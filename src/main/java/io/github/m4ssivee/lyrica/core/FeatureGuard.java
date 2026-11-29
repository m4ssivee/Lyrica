package io.github.m4ssivee.lyrica.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Runs the mod's per-frame and per-tick work so that a bug never crashes the game: the first
 * exception of a feature is logged once and turns only that feature off until reset (world join).
 */
public final class FeatureGuard {
    private final Set<String> off = ConcurrentHashMap.newKeySet();
    private final BiConsumer<String, Throwable> log;

    public FeatureGuard(BiConsumer<String, Throwable> log) {
        this.log = log;
    }

    public boolean on(String feature) {
        return !this.off.contains(feature);
    }

    /** Runs the feature unless it failed before; returns false when it is off or just failed. */
    public boolean run(String feature, Runnable work) {
        if (this.off.contains(feature)) {
            return false;
        }
        try {
            work.run();
            return true;
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            if (this.off.add(feature)) {
                try {
                    this.log.accept(feature, e);
                } catch (RuntimeException ignored) {
                }
            }
            return false;
        }
    }

    /** A yes/no check run under the guard; fallback when the feature is off or fails. */
    public boolean test(String feature, java.util.function.BooleanSupplier check, boolean fallback) {
        if (this.off.contains(feature)) {
            return fallback;
        }
        try {
            return check.getAsBoolean();
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            if (this.off.add(feature)) {
                try {
                    this.log.accept(feature, e);
                } catch (RuntimeException ignored) {
                }
            }
            return fallback;
        }
    }

    public void reset() {
        this.off.clear();
    }
}
