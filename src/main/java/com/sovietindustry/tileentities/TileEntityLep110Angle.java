package com.sovietindustry.tileentities;

import com.sovietindustry.models.ModelLep110Angle;

/** Tile entity of the 110 kV single-circuit angle pylon. */
public class TileEntityLep110Angle extends TileEntityLepPylon {
    public static final double LOW_Y = 8.45D;
    public static final double UP_Y = 10.31D;
    public static final double TOP_Y = 13.0D;
    public static final double SECTION_Y = 3.90D;

    public static final double ACTUAL_LOW_Y = LOW_Y + ModelLep110Angle.H_SHIFT;
    public static final double ACTUAL_UP_Y = UP_Y + ModelLep110Angle.H_SHIFT;
    public static final double ACTUAL_TOP_Y = TOP_Y + ModelLep110Angle.H_SHIFT + 1.0D;

    public static final double SHORT_ARM = ModelLep110Angle.ARM_SHORT;
    public static final double LONG_ARM = ModelLep110Angle.ARM_LONG;

    public static final double MOUNT_DROP = 0.15D;

    private static final double[][] MOUNTS = {
        {  SHORT_ARM, ACTUAL_LOW_Y - MOUNT_DROP, 0.0D },
        { -LONG_ARM,  ACTUAL_LOW_Y - MOUNT_DROP, 0.0D },
        { -SHORT_ARM, ACTUAL_UP_Y - MOUNT_DROP,  0.0D }
    };

    public TileEntityLep110Angle() {
    }

    @Override
    protected double[][] getLocalMounts() {
        return MOUNTS;
    }

    @Override
    public boolean hasAnchorStrings() {
        return true;
    }

    public static double legHalfWidth(double y) {
        double[][] k = {
            { 0.0D, 2.00D },
            { ACTUAL_LOW_Y, 0.56D },
            { ACTUAL_UP_Y + 0.85D, 0.56D },
            { ACTUAL_TOP_Y, 0.06D }
        };
        if (y <= k[0][0]) return k[0][1];
        for (int i = 0; i < k.length - 1; i++) {
            if (y <= k[i + 1][0]) {
                double f = (y - k[i][0]) / (k[i + 1][0] - k[i][0]);
                return k[i][1] + (k[i + 1][1] - k[i][1]) * f;
            }
        }
        return k[k.length - 1][1];
    }
}
