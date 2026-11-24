package io.github.m4ssivee.lyrica.core.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SettingSearch {
    private static final int MAX_HITS = 8;
    private static final List<SettingSearch.Hit> TABLE = List.of(
        new SettingSearch.Hit("scenes", "Size"),
        new SettingSearch.Hit("scenes", "Font"),
        new SettingSearch.Hit("scenes", "Colors"),
        new SettingSearch.Hit("scenes", "Save current as a scene"),
        new SettingSearch.Hit("scenes", "Remix"),
        new SettingSearch.Hit("scenes", "Neon"),
        new SettingSearch.Hit("scenes", "Chill"),
        new SettingSearch.Hit("scenes", "Street"),
        new SettingSearch.Hit("scenes", "Concert"),
        new SettingSearch.Hit("scenes", "Karaoke"),
        new SettingSearch.Hit("text", "Minecraft"),
        new SettingSearch.Hit("text", "Bold"),
        new SettingSearch.Hit("text", "Rounded"),
        new SettingSearch.Hit("text", "Poster"),
        new SettingSearch.Hit("text", "Handwritten"),
        new SettingSearch.Hit("text", "Add your own .ttf"),
        new SettingSearch.Hit("text", "Size"),
        new SettingSearch.Hit("text", "Letter spacing"),
        new SettingSearch.Hit("text", "Edge"),
        new SettingSearch.Hit("text", "Sung words"),
        new SettingSearch.Hit("text", "Highlight word"),
        new SettingSearch.Hit("text", "Words not sung yet"),
        new SettingSearch.Hit("text", "Take colors from the cover"),
        new SettingSearch.Hit("text", "ALL CAPS"),
        new SettingSearch.Hit("sync", "Follow player"),
        new SettingSearch.Hit("sync", "Timing for this song"),
        new SettingSearch.Hit("sync", "Earlier"),
        new SettingSearch.Hit("sync", "Later"),
        new SettingSearch.Hit("sync", "Tap here on each new line"),
        new SettingSearch.Hit("sync", "Wrong lyrics? Pick another match"),
        new SettingSearch.Hit("sync", "Load an .lrc file instead"),
        new SettingSearch.Hit("sync", "Reload"),
        new SettingSearch.Hit("surfaces", "Show scan in the world"),
        new SettingSearch.Hit("surfaces", "Write on"),
        new SettingSearch.Hit("surfaces", "Scan range"),
        new SettingSearch.Hit("surfaces", "Smallest area"),
        new SettingSearch.Hit("surfaces", "Stay on an area for"),
        new SettingSearch.Hit("surfaces", "Pick text colour from the blocks"),
        new SettingSearch.Hit("surfaces", "Skip glass, leaves and water"),
        new SettingSearch.Hit("surfaces", "When nothing fits"),
        new SettingSearch.Hit("motion", "A line arrives"),
        new SettingSearch.Hit("motion", "Words fill in"),
        new SettingSearch.Hit("motion", "A line leaves"),
        new SettingSearch.Hit("motion", "Speed"),
        new SettingSearch.Hit("motion", "Chorus gets a bigger entrance"),
        new SettingSearch.Hit("motion", "Stretch long notes (looove)"),
        new SettingSearch.Hit("motion", "Key words grow bigger"),
        new SettingSearch.Hit("motion", "Old lines kept"),
        new SettingSearch.Hit("motion", "Distance"),
        new SettingSearch.Hit("motion", "Move closer when something is in the way"),
        new SettingSearch.Hit("motion", "Idle sway"),
        new SettingSearch.Hit("effects", "Show intensity"),
        new SettingSearch.Hit("effects", "Word icons"),
        new SettingSearch.Hit("effects", "Icon placement"),
        new SettingSearch.Hit("effects", "Icon opacity"),
        new SettingSearch.Hit("effects", "Screen pulse"),
        new SettingSearch.Hit("effects", "Chorus burst"),
        new SettingSearch.Hit("effects", "Text glow on blocks"),
        new SettingSearch.Hit("effects", "Camera kick"),
        new SettingSearch.Hit("effects", "Water reflection"),
        new SettingSearch.Hit("effects", "Classic particles"),
        new SettingSearch.Hit("effects", "Word themes"),
        new SettingSearch.Hit("clip", "Frame guide"),
        new SettingSearch.Hit("clip", "Hide while recording"),
        new SettingSearch.Hit("clip", "Count down 3, 2, 1 first"),
        new SettingSearch.Hit("clip", "Show intensity at maximum"),
        new SettingSearch.Hit("pvp", "PvP mode"),
        new SettingSearch.Hit("pvp", "In a fight, lyrics become"),
        new SettingSearch.Hit("pvp", "A fight starts when"),
        new SettingSearch.Hit("pvp", "Show returns after"),
        new SettingSearch.Hit("pvp", "Clear space at crosshair"),
        new SettingSearch.Hit("pvp", "Turn all effects off in a fight")
    );

    private SettingSearch() {
    }

    public static List<SettingSearch.Hit> find(String query) {
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        List<SettingSearch.Hit> out = new ArrayList<>();
        if (q.isEmpty()) {
            return out;
        }

        for (SettingSearch.Hit h : TABLE) {
            if (h.label().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(h);
                if (out.size() == 8) {
                    break;
                }
            }
        }

        return out;
    }

    public record Hit(String pageId, String label) {
    }
}
