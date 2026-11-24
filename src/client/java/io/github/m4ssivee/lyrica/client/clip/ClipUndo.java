package io.github.m4ssivee.lyrica.client.clip;

import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.pvp.PvpMode;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ClipUndo {
    private static final int LIMIT = 30;
    private final ArrayDeque<ClipUndo.Snap> snaps = new ArrayDeque<>();

    public void record(Settings s, int looksNow) {
        this.snaps
            .push(
                new ClipUndo.Snap(
                    s.clipGuide,
                    s.clipHide,
                    s.clipCountdown,
                    s.clipMaxIntensity,
                    s.pvpMode,
                    s.fightStyle,
                    s.fightTriggers,
                    s.calmSeconds,
                    s.clearSpace,
                    s.fightEffectsOff,
                    List.copyOf(s.pvpServers),
                    looksNow
                )
            );

        while (this.snaps.size() > 30) {
            this.snaps.removeLast();
        }
    }

    public boolean any() {
        return !this.snaps.isEmpty();
    }

    public boolean newerThanLooks(int looksNow) {
        ClipUndo.Snap top = this.snaps.peek();
        return top != null && top.looksBefore() >= looksNow;
    }

    public void undo(Settings s) {
        ClipUndo.Snap top = this.snaps.poll();
        if (top != null) {
            s.clipGuide = top.guide();
            s.clipHide = top.hide();
            s.clipCountdown = top.countdown();
            s.clipMaxIntensity = top.max();
            s.pvpMode = top.pvpMode();
            s.fightStyle = top.style();
            s.fightTriggers = top.triggers();
            s.calmSeconds = top.calm();
            s.clearSpace = top.clear();
            s.fightEffectsOff = top.effectsOff();
            s.pvpServers = new ArrayList<>(top.servers());
        }
    }

    @Environment(EnvType.CLIENT)
    private record Snap(
        FrameGuide guide,
        int hide,
        boolean countdown,
        boolean max,
        PvpMode pvpMode,
        FightStyle style,
        int triggers,
        int calm,
        int clear,
        boolean effectsOff,
        List<String> servers,
        int looksBefore
    ) {
    }
}
