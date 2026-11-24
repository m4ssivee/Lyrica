package io.github.m4ssivee.lyrica.core.scene;

public enum RemixRoute {
    WALL,
    SKY;

    public static boolean wantsWall(int lineIndex) {
        return Math.floorMod(lineIndex, 2) == 0;
    }

    public static RemixRoute of(int lineIndex, boolean canvas) {
        return wantsWall(lineIndex) && canvas ? WALL : SKY;
    }
}
