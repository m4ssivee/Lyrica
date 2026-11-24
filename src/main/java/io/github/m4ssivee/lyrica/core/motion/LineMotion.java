package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Easing;

public final class LineMotion {
    private static final Entrance[] MIXED = new Entrance[]{Entrance.RISE, Entrance.POP, Entrance.TYPE, Entrance.SLIDE, Entrance.FLIP};
    private static final WordFill[] FILLS = new WordFill[]{WordFill.SWEEP, WordFill.BOUNCE, WordFill.GLOW};
    private static final Exit[] EXITS = new Exit[]{Exit.FADE, Exit.DUST, Exit.FALL};
    private static final int FILL_SALT = 739982445;
    private static final int EXIT_SALT = 695872825;
    static final float STAGGER = 0.45F;
    static final float RISE_DY = 0.8F;
    static final float RISE_FROM = 0.78F;
    static final float SWELL = 0.07F;
    static final float LIFT = 0.06F;
    static final float HOP = 0.2F;
    static final float HOP_MS = 380.0F;
    static final float GLOW_IN_MS = 180.0F;

    private LineMotion() {
    }

    public static Entrance pick(Entrance e, int lineSeed) {
        if (e == null) {
            return Entrance.RISE;
        } else {
            return e == Entrance.MIX ? MIXED[Math.floorMod(mix(lineSeed), MIXED.length)] : e;
        }
    }

    public static WordFill pick(WordFill f, int lineSeed) {
        if (f == null) {
            return WordFill.SWEEP;
        } else {
            return f == WordFill.MIX ? FILLS[Math.floorMod(mix(lineSeed ^ 739982445), FILLS.length)] : f;
        }
    }

    public static Exit pick(Exit x, int lineSeed) {
        if (x == null) {
            return Exit.FADE;
        } else {
            return x == Exit.MIX ? EXITS[Math.floorMod(mix(lineSeed ^ 695872825), EXITS.length)] : x;
        }
    }

    private static float time(float t) {
        return Float.isNaN(t) ? 0.0F : (float)Easing.clamp01(t);
    }

    private static int index(int word, int words) {
        return Math.clamp(word, 0, Math.max(words - 1, 0));
    }

    private static float local(float t, int word, int words) {
        float g = time(t);
        return words <= 1 ? g : (float)Easing.clamp01((g - 0.45F * index(word, words) / (words - 1)) / 0.55F);
    }

    private static float smooth(float t) {
        float x = (float)Easing.clamp01(t);
        return x * x * (3.0F - 2.0F * x);
    }

    static float settle(float e) {
        if (e >= 1.0F) {
            return 1.0F;
        }

        float u = e - 1.0F;
        return 1.0F + 2.2F * u * u * u + 1.2F * u * u;
    }

    public static Pose entrance(Entrance e, float t, int word, int words, int lineSeed) {
        if (!Float.isNaN(t) && t >= 1.0F) {
            return Pose.REST;
        }

        Entrance kind = pick(e, lineSeed);
        if (kind == Entrance.TYPE) {
            float g = time(t);
            float n = Math.max(words, 1);
            float r = (float)Easing.clamp01(g * n - index(word, words));
            return new Pose(0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.0F, r);
        }

        float lt = local(t, word, words);
        if (lt >= 1.0F) {
            return Pose.REST;
        }

        float out = (float)Easing.easeOutCubic(lt);
        switch (kind) {
            case POP:
                float scale = (float)Math.max(1.0, 1.35 + -0.3500000000000001 * Easing.easeOutBack(lt));
                return new Pose(0.0F, 0.0F, scale, scale, out, 0.0F, 1.0F);
            case SLIDE:
                float from = (lineSeed & 1) == 0 ? -1.5F : 1.5F;
                return new Pose(from * (1.0F - out), 0.0F, 1.0F, 1.0F, out, 0.0F, 1.0F);
            case FLIP:
                return new Pose(0.0F, 0.0F, 1.0F, out, out, 0.0F, 1.0F);
            default:
                float in = smooth(lt);
                float k = 0.78F + 0.22000003F * settle(in);
                return new Pose(0.0F, 0.8F * (1.0F - in), k, k, in, 0.0F, 1.0F);
        }
    }

    public static Pose exit(Exit x, float t, int word, int words, int lineSeed) {
        float g = time(t);
        if (g <= 0.0F) {
            return Pose.REST;
        }

        Exit kind = pick(x, lineSeed);
        switch (kind) {
            case DUST:
                float lt = local(g, word, words);
                return new Pose(0.0F, -0.5F * lt, 1.0F - 0.2F * lt, 1.0F - 0.2F * lt, 1.0F - lt, 0.0F, 1.0F);
            case FALL:
                float tilt = (index(word, words) & 1) == 0 ? 8.0F * g : -8.0F * g;
                float alpha = g >= 1.0F ? 0.0F : 1.0F - (float)Easing.clamp01((g - 0.6F) / 0.4F);
                return new Pose(0.0F, 1.2F * g * g, 1.0F, 1.0F, alpha, tilt, 1.0F);
            default:
                return new Pose(0.0F, 0.0F, 1.0F, 1.0F, 1.0F - smooth(g), 0.0F, 1.0F);
        }
    }

    public static float exitAlpha(Exit x, float t, int words) {
        float g = time(t);
        if (g <= 0.0F) {
            return 1.0F;
        }

        Exit kind = x != null && x != Exit.MIX ? x : Exit.FADE;

        return switch (kind) {
            case DUST -> 1.0F - local(g, Math.max(words - 1, 0), words);
            case FALL -> g >= 1.0F ? 0.0F : 1.0F - (float)Easing.clamp01((g - 0.6F) / 0.4F);
            default -> 1.0F - smooth(g);
        };
    }

    public static Pose fill(WordFill f, float fill, float msSinceWordStart) {
        WordFill kind = f != null && f != WordFill.MIX ? f : WordFill.SWEEP;
        float fl = time(fill);
        float s = (float)Math.sin(Math.PI * fl);
        float scale = 1.0F + 0.07F * s;
        float ms = Float.isNaN(msSinceWordStart) ? 0.0F : Math.max(msSinceWordStart, 0.0F);
        switch (kind) {
            case SWEEP:
                return new Pose(0.0F, -0.06F * s, scale, scale, 1.0F, 0.0F, fl);
            case BOUNCE:
                float u = (float)Easing.clamp01(ms / 380.0F);
                float hop = (float)Math.sin(Math.PI * u);
                return new Pose(0.0F, -0.2F * hop - 0.06F * s, scale, scale + 0.04F * hop, 1.0F, 0.0F, 1.0F);
            default:
                float in = smooth(ms / 180.0F);
                return new Pose(0.0F, -0.06F * s, scale, scale, in * (0.55F + 0.45F * s), 0.0F, 1.0F);
        }
    }

    private static int mix(int seed) {
        int h = seed * -1640531535;
        h ^= h >>> 15;
        h *= -2048144789;
        h ^= h >>> 13;
        return h & 2147483647;
    }
}
