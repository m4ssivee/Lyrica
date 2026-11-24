package io.github.m4ssivee.lyrica.core.settings;

public enum SceneKind {
    STAGE,
    GRAFFITI,
    CINEMA,
    KINETIC,
    MINIMAL,
    REMIX;

    public boolean writesOnBlocks() {
        return this == GRAFFITI || this == REMIX;
    }
}
