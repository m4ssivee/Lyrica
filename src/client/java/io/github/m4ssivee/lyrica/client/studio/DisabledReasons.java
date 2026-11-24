package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class DisabledReasons {
    private static final Map<String, String> TEXTS = new ConcurrentHashMap<>();
    public static final Supplier<String> NO_TRACK = () -> Session.get().hasTrack() ? null : text("lyrica.disabled.no_track");
    public static final Supplier<String> MINIMAL = () -> Session.get().sceneKind() == SceneKind.MINIMAL ? text("lyrica.disabled.minimal_fixed") : null;
    public static final Supplier<String> ON_SCREEN = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL, CINEMA -> text("lyrica.disabled.on_screen");
            default -> null;
        };
    };
    public static final Supplier<String> NOT_GRAFFITI = () -> Session.get().sceneKind().writesOnBlocks() ? null : text("lyrica.disabled.graffiti_only");
    public static final Supplier<String> ARRIVES = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL -> text("lyrica.disabled.minimal_fixed");
            case KINETIC -> text("lyrica.disabled.kinetic_words");
            default -> null;
        };
    };
    public static final Supplier<String> SWAY = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL -> text("lyrica.disabled.minimal_fixed");
            case CINEMA, GRAFFITI -> text("lyrica.disabled.still_lines");
            default -> null;
        };
    };
    public static final Supplier<String> OLD_LINES = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL -> text("lyrica.disabled.minimal_fixed");
            case CINEMA, GRAFFITI -> text("lyrica.disabled.still_lines");
            default -> null;
            case KINETIC -> text("lyrica.disabled.kinetic_words");
        };
    };
    public static final Supplier<String> BLOCK_GLOW = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL -> text("lyrica.disabled.minimal_fixed");
            default -> text("lyrica.disabled.graffiti_short");
            case GRAFFITI, REMIX -> null;
        };
    };
    public static final Supplier<String> BURST = () -> {
        return switch (Session.get().sceneKind()) {
            case MINIMAL -> text("lyrica.disabled.minimal_fixed");
            case CINEMA -> text("lyrica.disabled.not_cinema");
            default -> null;
        };
    };
    public static final Supplier<String> LATER = () -> text("lyrica.disabled.later");
    public static final Supplier<String> SHADER = () -> text("lyrica.disabled.shader");

    private static String text(String key) {
        return TEXTS.computeIfAbsent(key, x$0 -> I18n.get(x$0));
    }

    public static void clearCache() {
        TEXTS.clear();
    }

    private DisabledReasons() {
    }
}
