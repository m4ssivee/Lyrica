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

    private static int centre() {
        int cols = SkyPlace.columns(SkyPlace.halfWidth(LETTERS, WANTED, SIZE));
        return cols + cols / 2;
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
        assertEquals(Double.POSITIVE_INFINITY, probe(world)[centre()]);
    }

    @Test
    void treesWithGapsKeepTheLineInFrontOfTheTrees() {
        List<Box> world = new ArrayList<>();
        for (double i : new double[] {-6, -2, 2, 6}) {
            world.add(new Box(i - 0.6, -10, 7, i + 0.6, 20, 8)); // trees 7 blocks away, gaps between them
        }
        float d = place(world);
        assertTrue(d < 7.0, "line must be in front of the trees, was " + d);
        assertEquals(Double.POSITIVE_INFINITY, probe(world)[centre()]); // the centre ray passes a gap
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
        assertTrue(at[at.length / 3 - 1][0] - at[0][0] < 2 * SkyPlace.halfWidth(LETTERS, WANTED, SIZE));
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

    @Test
    void aThinPostBetweenTheOldColumnsIsSeen() {
        // a 0.3-wide post 10 blocks out, 2.5 blocks right of centre: the old 3 columns (x = 0 and
        // +-5.5 at 18, i.e. +-3.05 at 10) all missed it
        List<Box> world = List.of(new Box(2.35, -10, 10, 2.65, 20, 10.3));
        assertTrue(place(world) < 10.0, "the post must pull the line in front of it");
    }

    @Test
    void columnsGrowWithWidth() {
        assertEquals(3, SkyPlace.columns(0.5));
        assertEquals(9, SkyPlace.columns(5.5));
        assertEquals(15, SkyPlace.columns(11.0));
    }

    // ---- vertical placement (floor, ceiling, view) ----

    private static final double EYE = 65.62; // standing on a floor at y = 64

    private static SkyPlace.Column[] same(SkyPlace.Column c, int n) {
        SkyPlace.Column[] out = new SkyPlace.Column[n];
        java.util.Arrays.fill(out, c);
        return out;
    }

    private static SkyPlace.Fit solve(float pitch, SkyPlace.Column col) {
        float[] cands = SkyPlace.candidates(WANTED);
        boolean[] clear = new boolean[cands.length];
        java.util.Arrays.fill(clear, true);
        SkyPlace.View view = new SkyPlace.View(EYE, pitch, 35.0);
        return SkyPlace.solve(view, WANTED, 0.0, SIZE, cands, clear, Double.POSITIVE_INFINITY, same(col, cands.length), true, col);
    }

    private static void assertInside(SkyPlace.Fit f, SkyPlace.Column col, float shrink) {
        double h = SkyPlace.bottomBelow(f.distance(), SIZE) * shrink;
        if (!Double.isNaN(col.ceil())) {
            assertTrue(f.y() + h <= col.ceil(), "top " + (f.y() + h) + " above the ceiling " + col.ceil());
        }
        if (!Double.isNaN(col.floor())) {
            assertTrue(f.y() - h >= col.floor() + 0.5 - 1e-9, "bottom " + (f.y() - h) + " too near the floor");
        }
    }

    @Test
    void openFieldLevelViewIsUnchanged() {
        SkyPlace.Fit f = solve(0.0F, new SkyPlace.Column(64.0, Double.NaN));
        assertEquals(WANTED, f.distance(), 1e-4);
        assertEquals(Math.max(EYE, 64.0 + 1.0 + SkyPlace.bottomBelow(WANTED, SIZE)), f.y(), 1e-6);
        assertEquals(1.0F, f.shrink(), 1e-6);
    }

    @Test
    void underAThreeBlockCeilingTheLineStaysBelowIt() {
        SkyPlace.Column room = new SkyPlace.Column(64.0, 67.0);
        for (float pitch : new float[] {-40.0F, -25.0F, -10.0F, 0.0F, 10.0F, 25.0F}) {
            SkyPlace.Fit f = solve(pitch, room);
            assertInside(f, room, f.shrink());
            assertEquals(1.0F, f.shrink(), 1e-6, "a 3-block room holds an 18-block line at full size");
        }
    }

    @Test
    void lookingUpInACaveNeverPutsTheLineAboveTheRoof() {
        SkyPlace.Column cave = new SkyPlace.Column(64.0, 68.0);
        SkyPlace.Fit f = solve(-25.0F, cave); // the unclamped spot would be 7.6 blocks above the eye
        assertTrue(f.y() < 68.0);
        assertInside(f, cave, f.shrink());
    }

    @Test
    void aLowTunnelShrinksAndSitsAtEyeHeightThreeBlocksOut() {
        // floor 64, ceiling 65.8; a big line (500%) does not fit at any candidate, nor at 3 blocks at full size
        SkyPlace.Column tunnel = new SkyPlace.Column(64.0, 65.8);
        float[] cands = SkyPlace.candidates(36);
        boolean[] clear = new boolean[cands.length];
        java.util.Arrays.fill(clear, true);
        SkyPlace.Fit f = SkyPlace.solve(new SkyPlace.View(EYE, 0.0F, 35.0), 36, 0.0, 500, cands, clear,
            Double.POSITIVE_INFINITY, same(tunnel, cands.length), true, tunnel);
        assertEquals(SkyPlace.SHRUNK_DISTANCE, f.distance(), 1e-4);
        assertTrue(f.shrink() < 1.0F && f.shrink() >= SkyPlace.MIN_SHRINK, "shrink " + f.shrink());
        assertTrue(f.y() <= EYE);
        double h = SkyPlace.bottomBelow(f.distance(), 500) * f.shrink();
        assertTrue(f.y() + h <= 65.8 && f.y() - h >= 64.5 - 1e-9, f.toString());
    }

    @Test
    void shrinkNeverGoesBelowSixtyPercent() {
        SkyPlace.Column crawl = new SkyPlace.Column(64.0, 64.9);
        float[] cands = SkyPlace.candidates(WANTED);
        boolean[] clear = new boolean[cands.length];
        java.util.Arrays.fill(clear, true);
        SkyPlace.Fit f = SkyPlace.solve(new SkyPlace.View(EYE, 0.0F, 35.0), WANTED, 0.0, 400, cands, clear,
            Double.POSITIVE_INFINITY, same(crawl, cands.length), true, crawl);
        assertEquals(SkyPlace.SHRUNK_DISTANCE, f.distance(), 1e-4);
        assertEquals(SkyPlace.MIN_SHRINK, f.shrink(), 1e-6);
    }

    @Test
    void shrunkLineUsesTheNearestClearDistanceFromThree() {
        SkyPlace.Column crawl = new SkyPlace.Column(64.0, 64.9);
        float[] cands = SkyPlace.candidates(WANTED);
        boolean[] clear = new boolean[cands.length];
        java.util.Arrays.fill(clear, true);
        SkyPlace.Fit f = SkyPlace.solve(new SkyPlace.View(EYE, 0.0F, 35.0), WANTED, 0.0, SIZE, cands, clear,
            Double.POSITIVE_INFINITY, same(crawl, cands.length), false, crawl);
        // 3 blocks is blocked: the nearest clear candidate beyond it
        assertEquals(cands[cands.length - 1], f.distance(), 1e-4);
    }

    private static boolean inView(SkyPlace.Fit f, float pitch, double halfFov, float shrink) {
        double cp = Math.toRadians(Math.max(-StageSpot.MAX_PITCH, Math.min(StageSpot.MAX_PITCH, pitch)));
        double flat = Math.cos(cp) * f.distance();
        double h = SkyPlace.bottomBelow(f.distance(), SIZE) * shrink;
        double top = Math.toDegrees(Math.atan2(f.y() + h - EYE, flat));
        double bottom = Math.toDegrees(Math.atan2(f.y() - h - EYE, flat));
        return top <= -pitch + halfFov + 1e-6 && bottom >= -pitch - halfFov - 1e-6;
    }

    @Test
    void lookingDownOnFlatGroundKeepsTheLineOnScreen() {
        SkyPlace.Column flat = new SkyPlace.Column(64.0, Double.NaN);
        for (float pitch : new float[] {30.0F, 40.0F, 45.0F}) {
            SkyPlace.Fit f = solve(pitch, flat);
            assertTrue(inView(f, pitch, 35.0, f.shrink()), "pitch " + pitch + ": " + f);
            assertTrue(f.y() - SkyPlace.bottomBelow(f.distance(), SIZE) >= 64.5 - 1e-9, "pitch " + pitch + ": under ground " + f);
        }
    }

    @Test
    void liftThatStaysInViewIsKeptAsBefore() {
        // looking 20 degrees down over flat ground: the lifted line (bottom 1 block above ground) is in view
        SkyPlace.Fit f = solve(20.0F, new SkyPlace.Column(64.0, Double.NaN));
        assertEquals(WANTED, f.distance(), 1e-4);
        assertEquals(64.0 + 1.0 + SkyPlace.bottomBelow(WANTED, SIZE), f.y(), 1e-6);
    }

    @Test
    void liftOutOfViewUsesTheLowestHeightHalfABlockAboveGround() {
        // ground far below the view's top edge only near the player: the lowest allowed height is used
        SkyPlace.Fit f = solve(45.0F, new SkyPlace.Column(64.0, Double.NaN));
        double h = SkyPlace.bottomBelow(f.distance(), SIZE);
        assertTrue(f.y() < 64.0 + 1.0 + h, "must not use the full 1-block lift when it leaves the view");
    }

    @Test
    void settleKeepsTheCachedColumnRules() {
        SkyPlace.Column room = new SkyPlace.Column(64.0, 67.0);
        double y = SkyPlace.settle(new SkyPlace.View(EYE, -25.0F, 35.0), 18.0F, WANTED, 0.0, SIZE, 1.0F, room, false);
        assertTrue(y + SkyPlace.bottomBelow(18, SIZE) <= 67.0);
    }

    @Test
    void aTwoRowLineKeepsItsTopRowUnderTheCeiling() {
        SkyPlace.Column room = new SkyPlace.Column(64.0, 67.0);
        float[] cands = SkyPlace.candidates(WANTED);
        boolean[] clear = new boolean[cands.length];
        java.util.Arrays.fill(clear, true);
        for (float pitch : new float[] {-25.0F, 0.0F, 20.0F}) {
            SkyPlace.Fit f = SkyPlace.solve(new SkyPlace.View(EYE, pitch, 35.0), WANTED, 2.0, SIZE, 2, cands, clear,
                Double.POSITIVE_INFINITY, same(room, cands.length), true, room);
            double top = f.y() + (SkyPlace.bottomBelow(f.distance(), SIZE) + SkyPlace.extraAbove(f.distance(), SIZE, 2)) * f.shrink();
            assertTrue(top <= 67.0, "pitch " + pitch + ": top " + top + " " + f);
        }
    }

    @Test
    void rowsFollowTheLineLength() {
        assertEquals(1, SkyPlace.rows(20, 100));
        assertEquals(2, SkyPlace.rows(45, 100));
        assertEquals(3, SkyPlace.rows(200, 100));
    }
}
