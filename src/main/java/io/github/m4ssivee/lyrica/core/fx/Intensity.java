package io.github.m4ssivee.lyrica.core.fx;

public final class Intensity {
    private Intensity() {
    }

    public static Intensity.Levels of(int showIntensity, int step, int particleSetting) {
        float base = Math.clamp(showIntensity, 0, 100) / 100.0F;
        float frame = step <= 0 ? 1.0F : (step == 1 ? 0.5F : 0.0F);
        float setting = particleSetting <= 0 ? 1.0F : (particleSetting == 1 ? 0.5F : 0.0F);
        float scaled = base * frame;
        return new Intensity.Levels(scaled, scaled * setting, scaled, scaled * setting);
    }

    public record Levels(float pulse, float burst, float glow, float particles) {
    }
}
