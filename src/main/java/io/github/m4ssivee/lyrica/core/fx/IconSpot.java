package io.github.m4ssivee.lyrica.core.fx;

public final class IconSpot {
    private IconSpot() {
    }

    public static IconSpot.Spot place(IconPlace p, float boxX, float boxY, float boxW, float boxH, float cap, float[][] otherBoxes, int lineSeed) {
        if (p != null && p != IconPlace.AUTO) {
            IconSpot.Spot s = fixed(p, boxX, boxY, boxW, boxH, cap, lineSeed);
            return hits(s, otherBoxes) ? null : s;
        }

        IconPlace[] order = new IconPlace[]{IconPlace.TOP_RIGHT, IconPlace.TOP_LEFT, IconPlace.BESIDE, IconPlace.ABOVE};

        for (IconPlace o : order) {
            IconSpot.Spot s = fixed(o, boxX, boxY, boxW, boxH, cap, lineSeed);
            if (!hits(s, otherBoxes)) {
                return s;
            }
        }

        return null;
    }

    public static float follow(float spotX, float wideX, float wideW, float nowX, float nowW) {
        if (wideW <= 0.0F || nowW <= 0.0F) {
            return 0.0F;
        } else if (spotX >= wideX + wideW) {
            return nowX + nowW - (wideX + wideW);
        } else {
            return spotX <= wideX ? nowX - wideX : nowX + (spotX - wideX) / wideW * nowW - spotX;
        }
    }

    private static IconSpot.Spot fixed(IconPlace p, float x, float y, float w, float h, float cap, int seed) {
        float size = 1.6F * cap;
        float right = x + w;
        float top = y + h;

        return switch (p) {
            case TOP_LEFT -> new IconSpot.Spot(x - 0.5F * size, top + 0.3F * size, size, -12.0F);
            case BESIDE -> new IconSpot.Spot(right + 0.6F * size, y + h / 2.0F, size, 8.0F);
            case ABOVE -> new IconSpot.Spot(x + w / 2.0F, top + 0.65F * size, size, Math.floorMod(seed * -1640531535, 13) - 6.0F);
            default -> new IconSpot.Spot(right + 0.5F * size, top + 0.3F * size, size, 12.0F);
        };
    }

    private static boolean hits(IconSpot.Spot s, float[][] boxes) {
        if (boxes == null) {
            return false;
        }

        float half = s.size() / 2.0F;

        for (float[] b : boxes) {
            if (b != null && b.length >= 4 && s.x() - half < b[0] + b[2] && b[0] < s.x() + half && s.y() - half < b[1] + b[3] && b[1] < s.y() + half) {
                return true;
            }
        }

        return false;
    }

    public record Spot(float x, float y, float size, float tiltDeg) {
    }
}
