package com.sovietindustry.tileentities;

/**
 * Footprint of the traction substation: local X -7..6, local Z -3..3 around the master block.
 * Inputs are on local -Z (the side facing the player), outputs on +Z.
 */
public final class TractionLayout {
    private TractionLayout() {
    }

    public static final int LX_MIN = -7;
    public static final int LX_MAX = 6;
    public static final int LZ_MIN = -3;
    public static final int LZ_MAX = 3;
    public static final int HEIGHT = 10;

    /** {lx, lz, meta}: meta 0 = 110 kV input, 1 = contact network output. */
    public static final int[][] PORTS = {
        { -4, -3, 0 }, { 3, -3, 0 },
        { -6, 3, 1 }, { -2, 3, 1 }, { 1, 3, 1 }, { 5, 3, 1 }
    };

    /** World offset {dx, dz} of a local cell, for angles that are multiples of 90. */
    public static int[] toWorld(float angle, int lx, int lz) {
        double th = Math.toRadians(-angle);
        int c = (int) Math.round(Math.cos(th));
        int s = (int) Math.round(Math.sin(th));
        return new int[] { lx * c + lz * s, -lx * s + lz * c };
    }

    public static int[] toLocal(float angle, int dx, int dz) {
        return toWorld(-angle, dx, dz);
    }

    public static boolean isPort(int lx, int lz) {
        for (int[] p : PORTS) {
            if (p[0] == lx && p[1] == lz) return true;
        }
        return false;
    }

    /** Whether the multiblock occupies a cell (the whole ground slab plus the equipment). */
    public static boolean hasBlock(int lx, int dy, int lz) {
        if (dy == 0) return true;
        boolean portalColumn = lx == -7 || lx == -1 || lx == 0 || lx == 6;
        if (lz == -3 && portalColumn) return dy < HEIGHT;
        if (lz == 3 && (lx == -7 || lx == -4 || lx == 3 || lx == 6)) return dy <= 4;
        boolean transformer = (lx >= -5 && lx <= -3) || (lx >= 2 && lx <= 4);
        if (transformer && (lz == -1 || lz == 0)) return dy <= 3;
        if ((lx == -6 || lx == 5) && (lz == -1 || lz == 0)) return dy <= 2;
        if (lx >= -1 && lx <= 0 && lz >= -1 && lz <= 1) return dy <= 2;
        if (lz == 1 && ((lx >= -6 && lx <= -3) || (lx >= 2 && lx <= 5))) return dy <= 2;
        return false;
    }
}
