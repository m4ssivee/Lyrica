package io.github.m4ssivee.lyrica.core.settings;

import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.pvp.PvpMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Settings {
    public String activeScene = "stage";
    public Map<String, Look> looks = new HashMap<>();
    public List<Scene> custom = new ArrayList<>();
    public boolean enabled = true;
    public boolean firstRunDone = false;
    public FrameGuide clipGuide = FrameGuide.R9_16;
    /** Clip-mode hide bits added in 2.0.3: scoreboard, effect icons, boss bars, subtitles, titles. */
    public static final int CLIP_HIDE_NEW = 64 | 128 | 256 | 512 | 1024;
    public static final int CLIP_HIDE_ALL = 2047;
    public int clipHide = 55 | CLIP_HIDE_NEW;
    /** Hide bits the player has already had a say on; new ones start on. */
    public int clipHideKnown = 0;
    public boolean clipCountdown = false;
    public boolean clipMaxIntensity = false;
    public PvpMode pvpMode = PvpMode.AUTOMATIC;
    public FightStyle fightStyle = FightStyle.SMALL_LINE;
    public int fightTriggers = 1;
    public int calmSeconds = 8;
    public int clearSpace = 2;
    public boolean fightEffectsOff = true;
    public List<String> pvpServers = new ArrayList<>();
    public boolean welcomed = false;
    public String playerSource = "auto";

    public void clamp() {
        if (this.clipGuide == null) {
            this.clipGuide = FrameGuide.R9_16;
        }

        if (this.pvpMode == null) {
            this.pvpMode = PvpMode.AUTOMATIC;
        }

        if (this.fightStyle == null) {
            this.fightStyle = FightStyle.SMALL_LINE;
        }

        this.clipHide |= CLIP_HIDE_NEW & ~this.clipHideKnown;
        this.clipHideKnown = CLIP_HIDE_ALL;
        this.clipHide &= CLIP_HIDE_ALL;
        this.fightTriggers &= 15;
        this.calmSeconds = Math.max(3, Math.min(30, this.calmSeconds));
        this.clearSpace = Math.max(0, Math.min(2, this.clearSpace));
        Set<String> hosts = new LinkedHashSet<>();
        if (this.pvpServers != null) {
            for (String h : this.pvpServers) {
                if (h != null) {
                    String n = h.strip().toLowerCase(Locale.ROOT);
                    if (!n.isEmpty()) {
                        hosts.add(n);
                    }

                    if (hosts.size() == 32) {
                        break;
                    }
                }
            }
        }

        this.pvpServers = new ArrayList<>(hosts);
        this.playerSource = this.playerSource != null && !this.playerSource.isBlank() ? this.playerSource.strip() : "auto";
        if (this.playerSource.length() > 64) {
            this.playerSource = this.playerSource.substring(0, 64);
        }
    }

    public Settings copy() {
        Settings c = new Settings();
        c.activeScene = this.activeScene;
        c.enabled = this.enabled;
        c.firstRunDone = this.firstRunDone;
        c.clipGuide = this.clipGuide;
        c.clipHide = this.clipHide;
        c.clipHideKnown = this.clipHideKnown;
        c.clipCountdown = this.clipCountdown;
        c.clipMaxIntensity = this.clipMaxIntensity;
        c.pvpMode = this.pvpMode;
        c.fightStyle = this.fightStyle;
        c.fightTriggers = this.fightTriggers;
        c.calmSeconds = this.calmSeconds;
        c.clearSpace = this.clearSpace;
        c.fightEffectsOff = this.fightEffectsOff;
        c.pvpServers = this.pvpServers == null ? new ArrayList<>() : new ArrayList<>(this.pvpServers);
        c.welcomed = this.welcomed;
        c.playerSource = this.playerSource;
        c.looks = new HashMap<>();
        this.looks.forEach((k, v) -> c.looks.put(k, v.copy()));
        c.custom = new ArrayList<>();

        for (Scene s : this.custom) {
            c.custom.add(new Scene(s.id(), s.name(), s.kind(), s.builtIn(), s.look().copy()));
        }

        return c;
    }
}
