package com.sovietindustry.tileentities;

/** Dimensions and wire attachment points of the 330 kV tall pylon. */
public final class Lep330Tall {
    private Lep330Tall() {
    }

    public static final int HEIGHT = 36;
    public static final double TOP = 36.0D;
    public static final double FOOT_DEPTH = 1.0D;

    public static final int DISCS = 11;
    public static final double STRING_DROP = 2.22D;
    public static final double EYE_DROP = 0.12D;
    public static final double FORK_DROP = 0.75D;
    public static final int WIRES_PER_STRING = 2;
    public static final double WIRE_SPACING = 0.40D;

    public static final double MOUNT_DROP = EYE_DROP + STRING_DROP + FORK_DROP;

    public static final double LOWER_Y = 22.8D;
    public static final double LOWER_HALF = 7.1D;
    public static final double LOWER_ROOT_DEPTH = 1.45D;
    public static final double LOWER_TIP_DEPTH = 0.25D;
    public static final double LOWER_ROOT_Z = 0.70D;
    public static final double LOWER_TIP_Z = 0.26D;

    public static final double UPPER_Y = 29.3D;
    public static final double UPPER_HALF = 4.1D;
    public static final double UPPER_ROOT_DEPTH = 0.80D;
    public static final double UPPER_TIP_DEPTH = 0.22D;
    public static final double UPPER_ROOT_Z = 0.52D;
    public static final double UPPER_TIP_Z = 0.20D;

    public static final double BAR_Y = 35.35D;
    public static final double BAR_HALF = 1.80D;
    public static final double BAR_ROOT_DEPTH = 0.50D;
    public static final double BAR_TIP_DEPTH = 0.12D;
    public static final double BAR_ROOT_Z = 0.30D;
    public static final double BAR_TIP_Z = 0.14D;
    public static final double GROUND_DROP = 0.42D;

    private static final double[][] KEYS = {
        { 0.0D, 2.10D }, { LOWER_Y, 1.08D }, { UPPER_Y, 0.80D }, { BAR_Y, 0.40D }, { TOP, 0.38D }
    };

    public static double legHalf(double y) {
        if (y <= KEYS[0][0]) return KEYS[0][1];
        for (int i = 0; i < KEYS.length - 1; i++) {
            if (y <= KEYS[i + 1][0]) {
                double f = (y - KEYS[i][0]) / (KEYS[i + 1][0] - KEYS[i][0]);
                return KEYS[i][1] + (KEYS[i + 1][1] - KEYS[i][1]) * f;
            }
        }
        return KEYS[KEYS.length - 1][1];
    }

    public static double[][] mounts() {
        return new double[][] {
            { -LOWER_HALF, LOWER_Y - MOUNT_DROP, 0.0D },
            {  LOWER_HALF, LOWER_Y - MOUNT_DROP, 0.0D },
            { -UPPER_HALF, UPPER_Y - MOUNT_DROP, 0.0D }
        };
    }

    public static double[][] ground() {
        double y = BAR_Y - GROUND_DROP;
        return new double[][] {
            { -BAR_HALF, y, 0.0D },
            {  BAR_HALF, y, 0.0D }
        };
    }
}
