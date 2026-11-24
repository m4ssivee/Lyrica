package io.github.m4ssivee.lyrica.core;

import java.util.Locale;

public final class PlayerNames {
    private static final String[][] KNOWN = new String[][]{
        {"spotify", "Spotify"},
        {"applemusic", "Apple Music"},
        {"itunes", "iTunes"},
        {"msedge", "Edge"},
        {"chrome", "Chrome"},
        {"firefox", "Firefox"},
        {"opera", "Opera"},
        {"brave", "Brave"},
        {"tidal", "Tidal"},
        {"deezer", "Deezer"},
        {"amazonmusic", "Amazon Music"},
        {"youtubemusic", "YouTube Music"},
        {"foobar", "foobar2000"},
        {"musicbee", "MusicBee"},
        {"aimp", "AIMP"},
        {"vlc", "VLC"},
        {"winamp", "Winamp"},
        {"safari", "Safari"}
    };

    private PlayerNames() {
    }

    public static String friendly(String app) {
        if (app == null) {
            return "";
        }

        String id = app.strip();
        String low = id.toLowerCase(Locale.ROOT).replace(" ", "");

        for (String[] k : KNOWN) {
            if (low.contains(k[0])) {
                return k[1];
            }
        }

        return low.equals("music") ? "Apple Music" : id;
    }
}
