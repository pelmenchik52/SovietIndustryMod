package com.sovietindustry.tileentities;

import com.sovietindustry.models.ModelLep110x2;

/** Dimensions and wire attachment points of the 110 kV double-circuit pylon. */
public final class Lep110x2 {
    private Lep110x2() {
    }

    public static final int HEIGHT = 17;
    public static final double[] ARM_Y = { 13.6D, 11.5D, 9.4D };
    public static final double[] ARM_LEN = { 1.75D, 2.5D, 1.75D };
    public static final double[] ANGLE_ARM_LEN = { 2.25D, 3.0D, 2.25D };

    public static final double SUSPENSION_DROP = 1.15D;
    public static final double TENSION_DROP = 0.15D;
    public static final double GROUND_Y = 16.3D;

    public static final int[][] GROUPS = { { 0, 1, 2 }, { 3, 4, 5 } };

    public static double legHalf(double y, boolean angle) {
        double[][] k = angle
            ? new double[][] { { 0.0D, 2.15D }, { 9.4D, 0.58D }, { 14.45D, 0.58D }, { 16.2D, 0.06D } }
            : new double[][] { { 0.0D, 0.30D }, { 16.0D, 0.12D } };
        if (y <= k[0][0]) return k[0][1];
        for (int i = 0; i < k.length - 1; i++) {
            if (y <= k[i + 1][0]) {
                double f = (y - k[i][0]) / (k[i + 1][0] - k[i][0]);
                return k[i][1] + (k[i + 1][1] - k[i][1]) * f;
            }
        }
        return k[k.length - 1][1];
    }

    public static double[] mount(int index, double drop, boolean angle) {
        int arm = index % 3;
        double side = index < 3 ? 1.0D : -1.0D;
        double len = angle ? ANGLE_ARM_LEN[arm] : ARM_LEN[arm];
        return new double[] { side * len, ARM_Y[arm] + ModelLep110x2.H_SHIFT - drop, 0.0D };
    }

    public static double[] mount(int index, double drop) {
        return mount(index, drop, false);
    }
}
