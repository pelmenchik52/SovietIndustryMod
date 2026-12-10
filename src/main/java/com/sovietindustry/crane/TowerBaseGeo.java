package com.sovietindustry.crane;

import static com.sovietindustry.crane.TowerCraneGeo.*;

/** Tower crane base geometry. */
public final class TowerBaseGeo {
    private TowerBaseGeo() {}

    public static final int RADIUS = 2;
    public static final int SCAF_RADIUS = 1;

    public static final double PLATE_X0 = 1.35D, PLATE_X1 = 2.40D, PLATE_Z = 2.30D;
    public static final double BACK_X = 1.30D, BACK_Z0 = -2.40D, BACK_Z1 = -1.35D;

    public static final double PLATE_PITCH = BASE_PLATE_T + BASE_PLATE_GAP;

    public static double stackTop() {
        return BASE_DECK_TOP + 0.01D + (BASE_PLATES - 1) * PLATE_PITCH + BASE_PLATE_T;
    }

    public static double plateY(int i) {
        return BASE_DECK_TOP + 0.01D + BASE_PLATE_T * 0.5D + i * PLATE_PITCH;
    }

    public static final double DECK_T = 0.08D, DECK_DROP = 0.02D;
    public static final double DECK_HATCH_X0 = 0.30D, DECK_HATCH_Z = 0.50D;

    public static double[][] deckBoxes(double top) {
        double h = SCAF_HW, y1 = top - DECK_DROP, y0 = y1 - DECK_T, hz = DECK_HATCH_Z, hx = DECK_HATCH_X0;
        return new double[][] {
            { -h, y0, -h, h, y1, -hz },
            { -h, y0, hz, h, y1, h },
            { -h, y0, -hz, hx, y1, hz },
        };
    }

    private static double[][] local() {
        double h = SCAF_HW, t = SCAF_WALL, top = stackTop();
        double[][] deck = deckBoxes(BASE_BLOCKS);
        double[][] body = new double[][] {
            { -BASE_HW, 0.0D, -BASE_HW, BASE_HW, BASE_DECK_TOP, BASE_HW },
            { -h, 0.0D, -h, h, BASE_BLOCKS, -h + t },
            { -h, 0.0D, -h + t, -h + t, BASE_BLOCKS, h - t },
            { h - t, 0.0D, -h + t, h, BASE_BLOCKS, h - t },
            { PLATE_X0, BASE_DECK_TOP, -PLATE_Z, PLATE_X1, top, PLATE_Z },
            { -PLATE_X1, BASE_DECK_TOP, -PLATE_Z, -PLATE_X0, top, PLATE_Z },
            { -BACK_X, BASE_DECK_TOP, BACK_Z0, BACK_X, top, BACK_Z1 },
        };
        double[][] all = new double[body.length + deck.length][];
        System.arraycopy(body, 0, all, 0, body.length);
        System.arraycopy(deck, 0, all, body.length, deck.length);
        return all;
    }

    public static double[][] boxes(int facing) {
        return rotate(local(), facing);
    }

    private static double[][] rotate(double[][] src, int facing) {
        double[][] out = new double[src.length][];
        for (int i = 0; i < src.length; i++) {
            double[] b = src[i];
            double[] a = rot(b[0], b[2], facing), c = rot(b[3], b[5], facing);
            out[i] = new double[] {
                Math.min(a[0], c[0]), b[1], Math.min(a[1], c[1]),
                Math.max(a[0], c[0]), b[4], Math.max(a[1], c[1]) };
        }
        return out;
    }

    private static double[] rot(double x, double z, int facing) {
        switch (facing & 3) {
            case 1:  return new double[] { -z, x };
            case 2:  return new double[] { -x, -z };
            case 3:  return new double[] { z, -x };
            default: return new double[] { x, z };
        }
    }

    public static boolean needsCell(int facing, int dx, int dy, int dz) {
        return needsCell(boxes(facing), dx, dy, dz);
    }

    public static boolean needsCell(double[][] boxes, int dx, int dy, int dz) {
        if (dx == 0 && dz == 0) return true;
        double x0 = dx - 0.5D, x1 = dx + 0.5D, y0 = dy, y1 = dy + 1.0D, z0 = dz - 0.5D, z1 = dz + 0.5D;
        for (double[] b : boxes) {
            if (b[0] < x1 - 1.0E-6D && b[3] > x0 + 1.0E-6D
                && b[1] < y1 - 1.0E-6D && b[4] > y0 + 1.0E-6D
                && b[2] < z1 - 1.0E-6D && b[5] > z0 + 1.0E-6D) return true;
        }
        return false;
    }

    public static double[][] scaffoldBoxes() {
        return scaffoldBoxes(0);
    }

    public static double[][] scaffoldBoxes(int facing) {
        double h = SCAF_HW, t = SCAF_WALL, top = SCAF_BLOCKS + 0.5D;
        double[][] walls = new double[][] {
            { -h, 0.0D, -h, h, top, -h + t },
            { -h, 0.0D, h - t, h, top, h },
            { -h, 0.0D, -h + t, -h + t, top, h - t },
            { h - t, 0.0D, -h + t, h, top, h - t },
        };
        double[][] deck = deckBoxes(SCAF_BLOCKS);
        double[][] all = new double[walls.length + deck.length][];
        System.arraycopy(walls, 0, all, 0, walls.length);
        System.arraycopy(deck, 0, all, walls.length, deck.length);
        return rotate(all, facing);
    }
}
