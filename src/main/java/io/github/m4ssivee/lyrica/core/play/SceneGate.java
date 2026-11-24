package io.github.m4ssivee.lyrica.core.play;

public final class SceneGate {
    private SceneGate() {
    }

    public static boolean world(boolean lyricsShown, boolean demo, boolean studioOpen) {
        return lyricsShown && (!demo || studioOpen);
    }

    public static boolean hud(boolean lyricsShown, boolean demo, boolean studioOpen) {
        return lyricsShown && !demo && !studioOpen;
    }
}
