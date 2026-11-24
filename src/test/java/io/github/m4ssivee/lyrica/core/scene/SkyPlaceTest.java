package io.github.m4ssivee.lyrica.core.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A tiny view-space world: eye at the origin, x = right, y = up, z = forward.
 * Blocks are axis-aligned boxes; rays stop at the first box they enter.
 */
class SkyPlaceTest {
    private static final int WANTED = 18;
    private static final int LETTERS = 20;
    private static final int SIZE = 100;
    private static final double LIFT = 0.0;

    private record Box(double x0, double y0, double z0, double x1, double y1, double z1) {}

    /** Fraction of the way to (x, y, z) at which the ray first enters a box; +inf when it gets there. */
    private static double hitFraction(List<Box> world, double x, double y, double z) {
        double best = Double.POSITIVE_INFINITY;
        for (Box b : world) {
            double t0 = 0.0, t1 = 1.0;
            double[] d = {x, y, z};
            double[] lo = {b.x0, b.y0, b.z0};
            double[] hi = {b.x1, b.y1, b.z1};
            boolean miss = false;
            for (int a = 0; a < 3 && !miss; a++) {
                if (Math.abs(d[a]) < 1e-12) {
                    if (0 < lo[a] || 0 > hi[a]) miss = true;
                } else {
                    double ta = lo[a] / d[a], tb = hi[a] / d[a];
                    t0 = Math.max(t0, Math.min(ta, tb));
                    t1 = Math.min(t1, Math.max(ta, tb));
                    if (t0 > t1) miss = true;
                }
            }
            if (!miss) best = Math.min(best, t0);
        }
        return best;
    }

    /** What the client does: 9 rays to the rectangle at the wanted distance, as free depth per ray. */
    private static double[] probe(List<Box> world) {
        double[][] pts = SkyPlace.grid(WANTED, WANTED, LIFT, LETTERS, SIZE);
        double[] reach = new double[pts.length];
        for (int i = 0; i < pts.length; i++) {
            double f = hitFraction(world, pts[i][0], pts[i][1], pts[i][2]);
            reach[i] = f >= 1.0 ? Double.POSITIVE_INFINITY : f * WANTED;
        }
        return reach;
    }

    private static float place(List<Box> world) {
        return SkyPlace.choose(WANTED, true, probe(world));
    }

    /** A wall across the view at depth z, open where |x| < gapHalf and y in [gapLo, gapHi]. */
    private static List<Box> wallWithGap(double z, double gapHalf, double gapLo, double gapHi) {
        List<Box> w = new ArrayList<>();
        w.add(new Box(-50, -10, z, -gapHalf, 40, z + 1));
        w.add(new Box(gapHalf, -10, z, 50, 40, z + 1));
        w.add(new Box(-gapHalf, -10, z, gapHalf, gapLo, z + 1));
        w.add(new Box(-gapHalf, gapHi, z, gapHalf, 40, z + 1));
        return w;
    }

    @Test
    void openFieldKeepsTheWantedDistance() {
        assertEquals(WANTED, place(List.of()), 1e-4);
    }

    @Test
    void doorwayInAWallPutsTheLineInFrontOfTheWall() {
        // 9 blocks away, 2-block doorway in the middle, eye 1.62 above the floor.
        List<Box> world = wallWithGap(9, 1.0, -1.62, 0.38);
        float d = place(world);
        assertTrue(d < 9.0, "line must be in front of the wall, was " + d);
        assertTrue(d >= 6.0, "line should not be pulled in further than needed, was " + d);
        // the centre ray really goes through the doorway (the old rule would follow it out)
        assertEquals(Double.POSITIVE_INFINITY, probe(world)[4]);
    }

    @Test
    void treesWithGapsKeepTheLineInFrontOfTheTrees() {
        List<Box> world = new ArrayList<>();
        for (double i : new double[] {-6, -2, 2, 6}) {
            world.add(new Box(i - 0.6, -10, 7, i + 0.6, 20, 8)); // trees 7 blocks away, gaps between them
        }
        float d = place(world);
        assertTrue(d < 7.0, "line must be in front of the trees, was " + d);
        assertEquals(Double.POSITIVE_INFINITY, probe(world)[4]); // the centre ray passes a gap
    }

    @Test
    void everythingBlockedFallsBackToFour() {
        List<Box> world = List.of(new Box(-50, -50, 2, 50, 50, 3));
        assertEquals(SkyPlace.MIN_BLOCKS, place(world), 1e-4);
    }

    @Test
    void moveCloserOffKeepsTheOldBehaviour() {
        List<Box> world = List.of(new Box(-50, -50, 2, 50, 50, 3));
        assertEquals(WANTED, SkyPlace.choose(WANTED, false, probe(world)), 1e-4);
    }

    @Test
    void smallerRectangleCloserInFitsThroughWhatTheFarOneDoesNot() {
        // The rectangle shrinks with distance, so its rays are prefixes of the far rays:
        // checking each candidate's own 3x3 grid gives the same answer as the 9 far rays.
        for (List<Box> world : List.of(
                wallWithGap(9, 1.0, -1.62, 0.38),
                wallWithGap(12, 4.0, -3, 3),
                wallWithGap(15, 2.0, -2, 2),
                List.<Box>of(new Box(-50, -50, 5, 50, 50, 6)))) {
            float viaFar = place(world);
            float brute = SkyPlace.MIN_BLOCKS;
            float[] cands = SkyPlace.candidates(WANTED);
            boolean[] clear = new boolean[cands.length];
            for (int c = 0; c < cands.length; c++) {
                double[][] pts = SkyPlace.grid(cands[c], WANTED, LIFT, LETTERS, SIZE);
                clear[c] = true;
                for (double[] p : pts) {
                    if (hitFraction(world, p[0], p[1], p[2]) < 1.0) clear[c] = false;
                }
            }
            double[] reach = probe(world);
            double nearest = Double.POSITIVE_INFINITY;
            for (double r : reach) nearest = Math.min(nearest, r);
            brute = SkyPlace.pick(WANTED, cands, clear, nearest);
            assertEquals(brute, viaFar, 1e-4);
        }
        // a 6-wide gap 12 away: the far rectangle (11 wide) does not fit, a nearer, smaller one does
        float d = place(wallWithGap(12, 3.0, -4, 4));
        assertTrue(d < 12.0, "was " + d);
        double[][] at = SkyPlace.grid(d, WANTED, LIFT, LETTERS, SIZE);
        assertTrue(at[2][0] - at[0][0] < 2 * SkyPlace.halfWidth(LETTERS, WANTED, SIZE));
    }

    @Test
    void nearFirstSitsInFrontOfACloseObstacleEvenIfACandidateLooksClear() {
        float[] cands = SkyPlace.candidates(WANTED); // 18, 14, 11, 8, 6, 4
        boolean[] clear = {true, false, false, true, true, true}; // far one seen through a gap
        assertEquals(8.0F, SkyPlace.pick(WANTED, cands, clear, 9.5), 1e-4);
        // far obstacles (>= 60%) do not trigger it
        boolean[] all = {false, true, true, true, true, true};
        assertEquals(14.0F, SkyPlace.pick(WANTED, cands, all, 15.0), 1e-4);
    }

    @Test
    void candidatesScaleWithTheWantedDistance() {
        float[] c18 = SkyPlace.candidates(18);
        assertEquals(18.0F, c18[0], 1e-4);
        assertEquals(4.0F, c18[c18.length - 1], 1e-4);
        float[] c36 = SkyPlace.candidates(36);
        assertEquals(36.0F, c36[0], 1e-4);
        assertEquals(28.0F, c36[1], 1e-4);
        float[] c4 = SkyPlace.candidates(4);
        assertEquals(1, c4.length);
    }
}
