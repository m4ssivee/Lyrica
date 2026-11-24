package io.github.m4ssivee.lyrica.core.surface;

import java.util.ArrayList;
import java.util.List;

public final class CanvasRules {
    private CanvasRules() {
    }

    public static boolean allowed(Canvas c, boolean walls, boolean floors, boolean ceilings, int minW, int minH, boolean colorFromBlocks) {
        boolean on = switch (c.side().kind()) {
            case WALL -> walls;
            case FLOOR -> floors;
            case CEILING -> ceilings;
        };
        if (!on) {
            return false;
        }

        boolean big = c.w() >= minW && c.h() >= minH || c.side().kind() != Side.Kind.WALL && c.h() >= minW && c.w() >= minH;
        return big && (!colorFromBlocks || !Contrast.mixed(c));
    }

    public static List<Canvas> filter(List<Canvas> list, boolean walls, boolean floors, boolean ceilings, int minW, int minH, boolean colorFromBlocks) {
        List<Canvas> out = null;

        for (int i = 0; i < list.size(); i++) {
            boolean ok = allowed(list.get(i), walls, floors, ceilings, minW, minH, colorFromBlocks);
            if (!ok && out == null) {
                out = new ArrayList<>(list.subList(0, i));
            } else if (ok && out != null) {
                out.add(list.get(i));
            }
        }

        return out == null ? list : List.copyOf(out);
    }
}
