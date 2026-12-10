package com.sovietindustry.tileentities;

/** Dimensions and wire attachment points of the 500 kV pylon. */
public final class Lep500 {
    private Lep500() {
    }

    public static final double MAX_SPAN_500 = 225.0D;

    public static final int STRINGS = Lep750.STRINGS;
    public static final double STRING_SPACING = Lep750.STRING_SPACING;
    public static final int WIRES_PER_STRING = Lep750.WIRES_PER_STRING;
    public static final double BUNDLE_HALF = Lep750.BUNDLE_HALF;
    public static final double WIRE_SPACING = Lep750.WIRE_SPACING;

    public static final int HEIGHT = 25;
    public static final double LEG_BASE_X = 7.2D;
    public static final double LEG_TOP_X = 5.0D;
    public static final double LEG_TOP_Y = 20.8D;
    public static final double ARM_HALF = 10.0D;
    public static final double ARM_Y = LEG_TOP_Y;
    public static final double ARM_TOP_LEG_Y = ARM_Y + 0.5D;
    public static final double ARM_TOP_MID_Y = ARM_Y + 1.5D;
    public static final double HORN_TOP_Y = ARM_Y + 3.9D;
    public static final double HORN_SPREAD = 1.6D;
    public static final double HORN_TIP_OUT = 0.1D;
    public static final double GROUND_X = LEG_TOP_X + HORN_SPREAD + HORN_TIP_OUT;
    public static final double GROUND_Y = HORN_TOP_Y - 0.15D;
    public static final double[] PHASE_X = { -9.2D, 0.0D, 9.2D };

    public static final int DISCS = Lep750.DISCS - 2;
    public static final double DISC_STEP = 0.175D;
    public static final double STRING_TOP = ARM_Y - 0.10D;
    public static final double YOKE_Y = ARM_Y - 3.6D;
    public static final double MOUNT_Y = YOKE_Y - 0.40D;

    public static double discY(int k) {
        return STRING_TOP - 0.28D - k * DISC_STEP;
    }

    public static final double GUY_Z = 8.0D;
    public static final double GUY_ANCHOR_X = LEG_BASE_X;

    public static double legCentreX(double y) {
        double f = Math.max(0.0D, Math.min(1.0D, y / LEG_TOP_Y));
        return LEG_BASE_X + (LEG_TOP_X - LEG_BASE_X) * f;
    }

    public static double legHalf(double y) {
        if (y < 2.0D) {
            return 0.08D + (0.48D - 0.08D) * (y / 2.0D);
        }
        return 0.48D;
    }

    public static double armTri(double ax) {
        ax = Math.abs(ax);
        if (ax <= LEG_TOP_X) return 1.0D;
        return Math.max(0.0D, 1.0D - (ax - LEG_TOP_X) / (ARM_HALF - LEG_TOP_X));
    }

    public static double armBottomY(double x) {
        return ARM_Y;
    }

    public static double armTopY(double x) {
        double ax = Math.abs(x);
        if (ax <= LEG_TOP_X) return ARM_TOP_MID_Y;
        double f = Math.min(1.0D, (ax - LEG_TOP_X) / (ARM_HALF - LEG_TOP_X));
        return ARM_TOP_MID_Y + (ARM_TOP_LEG_Y - ARM_TOP_MID_Y) * f;
    }

    public static double[][] pMounts() {
        return new double[][] {
            { PHASE_X[0], MOUNT_Y, 0.0D },
            { PHASE_X[1], MOUNT_Y, 0.0D },
            { PHASE_X[2], MOUNT_Y, 0.0D }
        };
    }

    public static final int A_HEIGHT = 24;
    public static final double A_NECK_Y = 14.0D;
    public static final double A_MID_TOP = 15.0D;
    public static final double A_ANT_TOP = 23.0D;
    public static final double A_BASE_HALF = 2.9D;
    public static final double A_NECK_HALF = 0.62D;
    public static final double A_ANT_HALF = 0.07D;
    public static final double A_TOWER_X = 12.0D;
    public static final double A_MOUNT_Y = 13.6D;
    public static final double A_STRING_LEN = 2.9D;
    public static final double A_STANDOFF = 1.2D;
    public static final double A_GROUND_Y = A_ANT_TOP + 0.35D;
    public static final double A_LOOP_R = 6.0D;
    public static final double A_LOOP_RISE = 0.8D;
    public static final double A_SUP_STUB = 0.65D;
    public static final double A_FREE_R = 4.2D;
    public static final double A_FREE_DROP = 1.1D;

    public static double angleHalf(double y) {
        if (y <= A_NECK_Y) {
            double f = Math.max(0.0D, y / A_NECK_Y);
            return A_BASE_HALF + (A_NECK_HALF - A_BASE_HALF) * f;
        }
        if (y <= A_MID_TOP) return A_NECK_HALF * 0.92D;
        double f = Math.min(1.0D, (y - A_MID_TOP) / (A_ANT_TOP - A_MID_TOP));
        return A_NECK_HALF + (A_ANT_HALF - A_NECK_HALF) * Math.pow(f, 0.8D);
    }

    public static double towerX(int i) {
        return (i - 1) * A_TOWER_X;
    }

    public static double[][] aMounts() {
        return new double[][] {
            { towerX(0), A_MOUNT_Y, 0.0D },
            { towerX(1), A_MOUNT_Y, 0.0D },
            { towerX(2), A_MOUNT_Y, 0.0D }
        };
    }

    public static double[][] aGround() {
        return new double[][] {
            { towerX(0), A_GROUND_Y, 0.0D },
            { towerX(2), A_GROUND_Y, 0.0D }
        };
    }

    public static double[][] aSupport(int mount, int dir) {
        int n = mount + dir;
        if (n < 0 || n > 2) return null;
        double attachX = towerX(n) - dir * (angleHalf(A_MOUNT_Y) + A_SUP_STUB);
        double endX = towerX(mount) + dir * A_LOOP_R;
        return new double[][] {
            { attachX, A_MOUNT_Y, 0.0D },
            { endX, A_MOUNT_Y - A_LOOP_RISE, 0.0D }
        };
    }

    public static final double S_SUP_REACH = 4.2D;
    public static final double S_AUX_MIN_ANGLE_DEG = 120.0D;

    public static double[][] sMounts() {
        return new double[][] { { 0.0D, A_MOUNT_Y, 0.0D } };
    }

    public static double[] sSupportAttach() {
        return new double[] { angleHalf(A_MOUNT_Y) + A_SUP_STUB, A_MOUNT_Y, 0.0D };
    }

    public static double[] sSupportEnd() {
        double[] a = sSupportAttach();
        return new double[] { a[0] + S_SUP_REACH, A_MOUNT_Y - A_LOOP_RISE, 0.0D };
    }

    public static double[][] sGround() {
        return new double[][] { { 0.0D, A_GROUND_Y, 0.0D } };
    }

    public static double[] aFreeApex(int mount, int dir) {
        return new double[] { towerX(mount) + dir * A_FREE_R, A_MOUNT_Y - A_FREE_DROP, 0.0D };
    }
}
