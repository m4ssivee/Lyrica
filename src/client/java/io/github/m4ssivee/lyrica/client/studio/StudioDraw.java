package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.compat.RenderCompat;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

@Environment(EnvType.CLIENT)
public final class StudioDraw {
    private static final Map<Fonts.Face, Map<Integer, Boolean>> COVERAGE = new EnumMap<>(Fonts.Face.class);
    private static final Map<Fonts.Face, Float> MISSING_ADVANCE = new EnumMap<>(Fonts.Face.class);
    private static final Map<String, String> CUT = new LinkedHashMap<String, String>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<String, String> eldest) {
            return this.size() > 64;
        }
    };

    private StudioDraw() {
    }

    public static void icon(GuiGraphics g, StudioDraw.Icon icon, float x, float y, float size, int argb) {
        Gui2D.push(g);
        Gui2D.translate(g, x, y);
        Gui2D.scale(g, size / icon.texels, size / icon.texels);
        g.blit(Gui2D.TEXTURED, icon.texture, 0, 0, 0.0F, 0.0F, icon.texels, icon.texels, icon.texels, icon.texels, argb);
        Gui2D.pop(g);
    }

    public static void dashed(GuiGraphics g, Rect r, float radius, float thick, int argb) {
        float rad = Math.min(radius, Math.min(r.w(), r.h()) / 2.0F);
        float dash = 6.0F;
        float gap = 4.0F;

        for (float x = r.x() + rad + gap / 2.0F; x < r.right() - rad - 1.0F; x += dash + gap) {
            float w = Math.min(dash, r.right() - rad - x);
            Draw.rounded(g, new Rect(x, r.y(), w, thick), 0.0F, argb);
            Draw.rounded(g, new Rect(x, r.bottom() - thick, w, thick), 0.0F, argb);
        }

        for (float y = r.y() + rad + gap / 2.0F; y < r.bottom() - rad - 1.0F; y += dash + gap) {
            float h = Math.min(dash, r.bottom() - rad - y);
            Draw.rounded(g, new Rect(r.x(), y, thick, h), 0.0F, argb);
            Draw.rounded(g, new Rect(r.right() - thick, y, thick, h), 0.0F, argb);
        }

        float arcR = rad - thick / 2.0F;
        float length = (float)((Math.PI / 2) * arcR);

        for (float t = thick / 2.0F; t < length; t += thick) {
            if (!((t + gap / 2.0F) % (dash + gap) >= dash)) {
                double a = t / arcR;
                float dx = (float)(arcR * Math.cos(a));
                float dy = (float)(arcR * Math.sin(a));
                dot(g, r.right() - rad + dy, r.y() + rad - dx, thick, argb);
                dot(g, r.right() - rad + dx, r.bottom() - rad + dy, thick, argb);
                dot(g, r.x() + rad - dy, r.bottom() - rad + dx, thick, argb);
                dot(g, r.x() + rad - dx, r.y() + rad - dy, thick, argb);
            }
        }
    }

    private static void dot(GuiGraphics g, float cx, float cy, float size, int argb) {
        Draw.rounded(g, new Rect(cx - size / 2.0F, cy - size / 2.0F, size, size), 0.0F, argb);
    }

    public static Fonts.Face faceFor(Fonts.Face face, String s) {
        if (face.pixelFont()) {
            return face;
        }

        int i = 0;

        while (i < s.length()) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp < 32 || cp >= 127) && !covers(face, cp)) {
                return Fonts.Face.MINECRAFT;
            }
        }

        return face;
    }

    public static String ellipsize(Fonts.Face face, String s, float size, float maxWidth) {
        if (Draw.width(face, s, size) <= maxWidth) {
            return s;
        }

        String key = face + "|" + size + "|" + maxWidth + "|" + s;
        String hit = CUT.get(key);
        if (hit == null) {
            hit = cut(face, s, size, maxWidth);
            CUT.put(key, hit);
        }

        return hit;
    }

    private static String cut(Fonts.Face face, String s, float size, float maxWidth) {
        int end = s.length();

        while (end > 0 && Draw.width(face, s.substring(0, end) + "…", size) > maxWidth) {
            end = s.offsetByCodePoints(end, -1);
        }

        return s.substring(0, end).stripTrailing() + "…";
    }

    public static void clearCache() {
        COVERAGE.clear();
        MISSING_ADVANCE.clear();
        CUT.clear();
    }

    private static boolean covers(Fonts.Face face, int cp) {
        return COVERAGE.computeIfAbsent(face, f -> new HashMap<>()).computeIfAbsent(cp, c -> {
            Style probe = probeStyle(face);
            float missing = MISSING_ADVANCE.computeIfAbsent(face, f -> advance(probe, 888));
            return advance(probe, c) != missing;
        });
    }

    private static float advance(Style style, int cp) {
        return Minecraft.getInstance().font.getSplitter().stringWidth(FormattedCharSequence.forward(new String(Character.toChars(cp)), style));
    }

    private static Style probeStyle(Fonts.Face face) {
        String file = switch (face) {
            case UI -> "ui";
            case UI_BOLD -> "ui_bold";
            case BOLD -> "bold";
            case CUSTOM -> Fonts.hasCustomFont() ? "custom" : "bold";
            case ROUNDED -> "rounded";
            case POSTER -> "poster";
            case HANDWRITTEN -> "handwritten";
            case MINECRAFT -> throw new IllegalArgumentException("the Minecraft face has no probe");
        };
        return RenderCompat.fontStyle(Identifier.fromNamespaceAndPath("lyrica", "probe_" + file));
    }

    @Environment(EnvType.CLIENT)
    public enum Icon {
        SCENES(18),
        TEXT(18),
        SURFACES(18),
        MOTION(18),
        EFFECTS(18),
        SYNC(18),
        CLIP(18),
        PVP(18),
        UNDO(16),
        PLAY(14),
        CLOSE(14);

        final Identifier texture = Identifier.fromNamespaceAndPath("lyrica", "textures/gui/icons/" + this.name().toLowerCase(Locale.ROOT) + ".png");
        final int texels;

        Icon(int designSize) {
            this.texels = designSize * 3;
        }
    }
}
