package io.github.m4ssivee.lyrica.core.surface;

import java.util.ArrayList;
import java.util.List;

public final class FaceGrids {
    public static final byte OPEN = 0;
    public static final byte SOLID = 1;
    public static final byte OTHER = 2;

    private FaceGrids() {
    }

    public static byte classify(boolean collisionEmpty, boolean outlineEmpty, boolean fluid, boolean fullCube, boolean solidRender, boolean skipSeeThrough) {
        if (fluid) {
            return 2;
        } else if (outlineEmpty) {
            return 0;
        } else {
            return (byte)(!collisionEmpty && fullCube && (!skipSeeThrough || solidRender) ? 1 : 2);
        }
    }

    public static List<FaceGrid> build(byte[] kinds, int[] colors, SweepPlan box, boolean walls, boolean floors, boolean ceilings, int minFaces) {
        FaceGrids.Builder b = new FaceGrids.Builder(kinds, colors, box, walls, floors, ceilings, minFaces);

        while (!b.step(Integer.MAX_VALUE)) {
        }

        return b.grids();
    }

    public static final class Builder {
        private final byte[] kinds;
        private final int[] colors;
        private final SweepPlan box;
        private final boolean[] sideOn = new boolean[6];
        private final int minFaces;
        private final List<FaceGrid> out = new ArrayList<>();
        private final int[] o;
        private final int[] sz;
        private final int[] p = new int[3];
        private int side;
        private int plane;
        private int lastCells;

        public Builder(byte[] kinds, int[] colors, SweepPlan box, boolean walls, boolean floors, boolean ceilings, int minFaces) {
            this.kinds = kinds;
            this.colors = colors;
            this.box = box;
            this.minFaces = Math.max(1, minFaces);

            for (Side s : Side.values()) {
                this.sideOn[s.ordinal()] = switch (s.kind()) {
                    case WALL -> walls;
                    case FLOOR -> floors;
                    case CEILING -> ceilings;
                };
            }

            this.o = new int[]{box.ox(), box.oy(), box.oz()};
            this.sz = new int[]{box.sx(), box.sy(), box.sz()};
            this.skipOff();
        }

        public boolean done() {
            return this.side >= 6;
        }

        public int lastStepCells() {
            return this.lastCells;
        }

        public boolean step(int budget) {
            this.lastCells = 0;

            while (!this.done()) {
                Side s = Side.values()[this.side];
                int na = axis(s);
                int ua = na == 0 ? 2 : 0;
                int va = na == 1 ? 2 : 1;
                int cost = 2 * this.sz[ua] * this.sz[va];
                if (this.lastCells > 0 && (long)this.lastCells + cost > budget) {
                    break;
                }

                this.lastCells = this.lastCells + this.plane(s, na, ua, va);
                if (++this.plane >= this.sz[na]) {
                    this.plane = 0;
                    this.side++;
                    this.skipOff();
                }
            }

            return this.done();
        }

        public List<FaceGrid> grids() {
            return this.out;
        }

        private void skipOff() {
            while (this.side < 6 && !this.sideOn[this.side]) {
                this.side++;
            }
        }

        private static int axis(Side s) {
            return s.nx() != 0 ? 0 : (s.ny() != 0 ? 1 : 2);
        }

        private int plane(Side s, int na, int ua, int va) {
            int count = 0;
            int cells = 0;

            for (int pass = 0; pass < 2; pass++) {
                FaceGrid g = pass == 0 ? null : new FaceGrid(s, this.o[na] + this.plane, this.o[ua], this.o[va], this.sz[ua], this.sz[va]);

                for (int v = 0; v < this.sz[va]; v++) {
                    for (int u = 0; u < this.sz[ua]; u++) {
                        cells++;
                        this.p[na] = this.o[na] + this.plane;
                        this.p[ua] = this.o[ua] + u;
                        this.p[va] = this.o[va] + v;
                        int i = this.box.index(this.p[0], this.p[1], this.p[2]);
                        if (this.kinds[i] == 1) {
                            int j = this.box.index(this.p[0] + s.nx(), this.p[1] + s.ny(), this.p[2] + s.nz());
                            if (j >= 0 && this.kinds[j] == 0) {
                                if (g == null) {
                                    count++;
                                } else {
                                    g.set(this.p[ua], this.p[va], 0xFF000000 | this.colors[i]);
                                }
                            }
                        }
                    }
                }

                if (pass == 0 && count < this.minFaces) {
                    break;
                }

                if (g != null) {
                    this.out.add(g);
                }
            }

            return cells;
        }
    }
}
