package io.github.m4ssivee.lyrica.core.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class CanvasFinderTest {
    @Test
    void fullWallIsOneCanvas() {
        FaceGrid g = new FaceGrid(Side.NORTH, 0, 10, 60, 7, 4);
        for (int u = 0; u < 7; u++) {
            for (int v = 0; v < 4; v++) {
                g.set(10 + u, 60 + v, 0xFF808080);
            }
        }

        List<Canvas> found = CanvasFinder.find(g, 3, 2);
        assertEquals(1, found.size());
        Canvas c = found.get(0);
        assertEquals(10, c.u0());
        assertEquals(60, c.v0());
        assertEquals(7, c.w());
        assertEquals(4, c.h());
        assertEquals(0xFF808080, c.avgColor());
    }
}
