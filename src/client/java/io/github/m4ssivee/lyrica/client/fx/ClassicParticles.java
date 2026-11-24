package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.core.fx.FxTheme;
import java.util.SplittableRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

@Environment(EnvType.CLIENT)
final class ClassicParticles {
    static final int MAX = 6;
    private static final int QUEUE = 4;
    private final FxTheme[] themes = new FxTheme[4];
    private final double[] pos = new double[12];
    private final int[] counts = new int[4];
    private final SplittableRandom random = new SplittableRandom(7L);
    private int size;

    void queue(FxTheme t, double x, double y, double z, int count) {
        if (this.size < 4 && count > 0) {
            this.themes[this.size] = t;
            this.pos[this.size * 3] = x;
            this.pos[this.size * 3 + 1] = y;
            this.pos[this.size * 3 + 2] = z;
            this.counts[this.size] = Math.min(6, count);
            this.size++;
        }
    }

    void clear() {
        this.size = 0;
    }

    void tick(Minecraft mc) {
        if (this.size != 0) {
            if (mc.level != null && !mc.isPaused()) {
                for (int i = 0; i < this.size; i++) {
                    ParticleOptions type = type(this.themes[i]);

                    for (int k = 0; k < this.counts[i]; k++) {
                        mc.level
                            .addParticle(
                                type,
                                this.pos[i * 3] + this.spread(0.6),
                                this.pos[i * 3 + 1] + this.spread(0.3),
                                this.pos[i * 3 + 2] + this.spread(0.6),
                                this.spread(0.02),
                                0.02 + this.random.nextDouble() * 0.02,
                                this.spread(0.02)
                            );
                    }
                }
            }

            this.size = 0;
        }
    }

    private double spread(double r) {
        return (this.random.nextDouble() * 2.0 - 1.0) * r;
    }

    private static ParticleOptions type(FxTheme t) {
        return switch (t) {
            case LOVE -> ParticleTypes.HEART;
            case FIRE -> ParticleTypes.FLAME;
            case RAIN -> ParticleTypes.FALLING_WATER;
            case STARS -> ParticleTypes.END_ROD;
            case SNOW -> ParticleTypes.SNOWFLAKE;
            case NIGHT -> ParticleTypes.ENCHANT;
            case MONEY -> ParticleTypes.HAPPY_VILLAGER;
            case MUSIC -> ParticleTypes.NOTE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case FLOWERS -> ParticleTypes.CHERRY_LEAVES;
        };
    }
}
