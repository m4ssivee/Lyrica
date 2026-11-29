package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.core.FontFiles;
import io.github.m4ssivee.lyrica.core.settings.FontChoice;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class Fonts {
    public static final float NOMINAL = 16.0F;
    public static final float BASELINE = 7.0F;
    private static final int[] UI_TIERS = new int[]{8, 10, 12, 14, 17, 20, 24, 28};
    private static final int[] HEADING_TIERS = new int[]{12, 14, 17, 20, 24, 28, 34, 40, 48, 56, 68};
    private static final int[] DISPLAY_TIERS = new int[]{20, 24, 28, 34, 40, 48, 56, 68};
    private static final float MAX_SHRINK = 1.04F;
    private static final int CACHE_SIZE = 256;
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static String customName = "";

    private Fonts() {
    }

    public static boolean hasCustomFont() {
        return !customName.isEmpty();
    }

    public static String customFontName() {
        return customName;
    }

    public static void loadCustomFont(Path fontDir, Path packDir) {
        try {
            Files.createDirectories(fontDir);

            Optional<Path> ttf;
            try (Stream<Path> files = Files.list(fontDir)) {
                ttf = files.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(ttf|otf)"))
                    .min(Comparator.comparing(f -> f.getFileName().toString().toLowerCase(Locale.ROOT)));
            }

            deleteTree(packDir);
            if (ttf.isEmpty()) {
                return;
            }

            if (!FontFiles.looksLikeFont(head(ttf.get()), Files.size(ttf.get()))) {
                LOGGER.warn("{} is not a TrueType or OpenType font; the Custom face stays Bold", ttf.get().getFileName());
                return;
            }

            Path fonts = packDir.resolve("resourcepacks/custom_font/assets/lyrica/font");
            Files.createDirectories(fonts);
            Files.copy(ttf.get(), fonts.resolve("custom.ttf"), StandardCopyOption.REPLACE_EXISTING);

            for (int tier : HEADING_TIERS) {
                Files.writeString(fonts.resolve(tier == 20 ? "custom.json" : "custom_" + tier + ".json"), definition(tier), StandardCharsets.UTF_8);
            }

            Files.writeString(
                fonts.resolve("probe_custom.json"),
                "{\"providers\":[{\"type\":\"ttf\",\"file\":\"lyrica:custom.ttf\",\"size\":64.0,\"oversample\":1.0}]}",
                StandardCharsets.UTF_8
            );
            ModContainer mod = FabricLoader.getInstance().getModContainer("lyrica").orElseThrow();
            boolean ok = ResourceLoader.registerBuiltinPack(
                Identifier.fromNamespaceAndPath("lyrica", "custom_font"),
                new Fonts.PackFolder(mod, packDir),
                Component.literal("Lyrica: " + ttf.get().getFileName()),
                PackActivationType.ALWAYS_ENABLED
            );
            if (ok) {
                customName = ttf.get().getFileName().toString();
            }

            LOGGER.info("Custom font {}: {}", ttf.get().getFileName(), ok ? "loaded" : "not registered");
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not load a custom font from {}: {}", fontDir, e.toString());
        }
    }

    private static byte[] head(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return in.readNBytes(4);
        }
    }

    private static String definition(int tier) {
        return String.format(
            Locale.ROOT,
            "{\"providers\":[{\"type\":\"ttf\",\"file\":\"lyrica:custom.ttf\",\"size\":%.1f,\"oversample\":%.4f,\"shift\":[0.0,0.0]},{\"type\":\"reference\",\"id\":\"minecraft:include/default\"}]}",
            16.0F,
            tier / 16.0F
        );
    }

    private static void deleteTree(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (Stream<Path> all = Files.walk(dir)) {
                for (Path p : all.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(p);
                }
            }
        }
    }

    public static Fonts.Face of(FontChoice c) {
        return switch (c) {
            case MINECRAFT -> Fonts.Face.MINECRAFT;
            case BOLD -> Fonts.Face.BOLD;
            case ROUNDED -> Fonts.Face.ROUNDED;
            case POSTER -> Fonts.Face.POSTER;
            case HANDWRITTEN -> Fonts.Face.HANDWRITTEN;
            case CUSTOM -> hasCustomFont() ? Fonts.Face.CUSTOM : Fonts.Face.BOLD;
        };
    }

    public static void clearCache() {
        for (Fonts.Face face : Fonts.Face.values()) {
            for (Fonts.ShapeCache cache : face.caches) {
                cache.clear();
            }
        }
    }

    public static float emUnits(Fonts.Face face) {
        return face.pixelFont() ? 10.0F : 16.0F;
    }

    public static FormattedCharSequence sequence(Fonts.Face face, int tier, String s) {
        return shaped(face, tier, s).text();
    }

    public static float unitWidth(Fonts.Face face, String s) {
        return s.isEmpty() ? 0.0F : shaped(face, face.tiers.length - 1, s).width();
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static Fonts.Shaped shaped(Fonts.Face face, int tier, String s) {
        if (face == Fonts.Face.CUSTOM && !hasCustomFont()) {
            face = Fonts.Face.BOLD;
        }

        Fonts.ShapeCache cache = face.caches[tier];
        Fonts.Shaped hit = cache.get(s);
        if (hit == null) {
            FormattedCharSequence seq = FormattedCharSequence.forward(s, face.styles[tier]);
            hit = new Fonts.Shaped(seq, font().getSplitter().stringWidth(seq));
            cache.put(s, hit);
        }

        return hit;
    }

    @Environment(EnvType.CLIENT)
    public enum Face {
        UI("ui", Fonts.UI_TIERS, 0.7275F),
        UI_BOLD("ui_bold", Fonts.UI_TIERS, 0.7275F),
        MINECRAFT(null, new int[]{0}, 0.7F),
        BOLD("bold", Fonts.HEADING_TIERS, 0.73F),
        ROUNDED("rounded", Fonts.DISPLAY_TIERS, 0.705F),
        POSTER("poster", Fonts.DISPLAY_TIERS, 0.7F),
        HANDWRITTEN("handwritten", Fonts.DISPLAY_TIERS, 0.61F),
        CUSTOM("custom", Fonts.HEADING_TIERS, 0.73F);

        final float capHeight;
        private final int[] tiers;
        private final Style[] styles;
        private final Fonts.ShapeCache[] caches;

        Face(String file, int[] tiers, float capHeight) {
            this.tiers = tiers;
            this.capHeight = capHeight;
            this.styles = new Style[tiers.length];
            this.caches = new Fonts.ShapeCache[tiers.length];

            for (int i = 0; i < tiers.length; i++) {
                this.styles[i] = file == null
                    ? Style.EMPTY
                    : Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath("lyrica", tiers[i] == 20 ? file : file + "_" + tiers[i])));
                this.caches[i] = new Fonts.ShapeCache();
            }
        }

        public boolean pixelFont() {
            return this == MINECRAFT;
        }

        public float capHeight() {
            return this.capHeight;
        }

        public int tier(float pixelsPerEm) {
            int best = 0;

            for (int i = 1; i < this.tiers.length; i++) {
                if (this.tiers[i] <= pixelsPerEm * 1.04F) {
                    best = i;
                }
            }

            return best;
        }
    }

    @Environment(EnvType.CLIENT)
    private record PackFolder(ModContainer mod, Path root) implements ModContainer {
        @Override
        public ModMetadata getMetadata() {
            return this.mod.getMetadata();
        }

        @Override
        public List<Path> getRootPaths() {
            return List.of(this.root);
        }

        @Override
        public ModOrigin getOrigin() {
            return this.mod.getOrigin();
        }

        @Override
        public Optional<ModContainer> getContainingMod() {
            return Optional.empty();
        }

        @Override
        public Collection<ModContainer> getContainedMods() {
            return List.of();
        }

        @Deprecated
        @Override
        public Path getRootPath() {
            return this.root;
        }

        @Deprecated
        @Override
        public Path getPath(String file) {
            return this.root.resolve(file);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class ShapeCache extends LinkedHashMap<String, Fonts.Shaped> {
        ShapeCache() {
            super(64, 0.75F, true);
        }

        @Override
        protected boolean removeEldestEntry(Entry<String, Fonts.Shaped> eldest) {
            return this.size() > 256;
        }
    }

    @Environment(EnvType.CLIENT)
    record Shaped(FormattedCharSequence text, float width) {
    }
}
