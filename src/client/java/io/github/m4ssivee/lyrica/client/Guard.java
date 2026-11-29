package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.core.FeatureGuard;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every world, HUD and tick callback of the mod runs through here: a bug turns one feature off, never the game. */
@Environment(EnvType.CLIENT)
public final class Guard {
    private static final Logger LOG = LoggerFactory.getLogger("lyrica");
    private static final FeatureGuard GUARD = new FeatureGuard(
        (feature, error) -> LOG.error("Lyrica: '{}' failed and is turned off until you join a world again", feature, error)
    );

    private Guard() {
    }

    public static boolean run(String feature, Runnable work) {
        return GUARD.run(feature, work);
    }

    public static boolean test(String feature, BooleanSupplier check, boolean fallback) {
        return GUARD.test(feature, check, fallback);
    }

    public static boolean on(String feature) {
        return GUARD.on(feature);
    }

    /** On world join: every feature gets another chance. */
    public static void reset() {
        GUARD.reset();
    }
}
