package com.sovietindustry.crane;

/** Tower crane geometry. */
public final class TowerCraneGeo {
    private TowerCraneGeo() {}

    public static final double TOWER_HW = 0.85D;

    public static final int    SCAF_BLOCKS = 3;
    public static final double SCAF_HW     = 1.20D;
    public static final double SCAF_COL_HW = 0.5D;
    public static final double SCAF_WALL   = 0.06D;
    public static final double HATCH_HW = 0.42D;

    public static final int    BASE_BLOCKS   = 3;
    public static final double BASE_HW       = 2.50D;
    public static final double BASE_DECK_TOP = 0.26D;
    public static final int    BASE_PLATES    = 8;
    public static final double BASE_PLATE_T   = 0.20D;
    public static final double BASE_PLATE_GAP = 0.02D;

    public static final double BASE_H   = 0.25D;
    public static final double RING_R   = 1.15D;
    public static final double RING_TOP = 1.00D;
    public static final double DECK_TOP = 1.30D;

    public static final double JIB_Y  = 5.00D;
    public static final double APEX_Y = 17.00D;

    public static final double JIB_U0      = 1.00D;
    public static final double JIB_LEN     = 40.00D;
    public static final int    JIB_PANELS  = 26;
    public static final double JIB_PANEL   = (JIB_LEN - JIB_U0) / JIB_PANELS;
    public static final double JIB_TAPER45 = JIB_U0 + JIB_PANEL;
    public static final double JIB_TAPER30 = JIB_U0 + JIB_PANEL * (JIB_PANELS - 2);

    public static final double JIB_HW_ROOT = 0.95D;
    public static final double JIB_HW_MAIN = 0.62D;
    public static final double JIB_HW_TIP  = 0.18D;

    public static final double JIB_H0     = 2.00D;
    public static final double JIB_H_ROOT = 0.15D;
    public static final double JIB_H_TIP  = 0.00D;

    public static final double FRONT_STAY_U = 0.57D * JIB_LEN;

    public static final double CJ_A0     = 1.00D;
    public static final int    CJ_PANELS = 10;
    public static final double CJ_H      = 1.80D;
    public static final double CJ_LEN    = CJ_A0 + CJ_PANELS * CJ_H;
    public static final double CJ_HW     = 0.60D;
    public static final double CJ_H_ROOT = 0.15D;
    public static final double CJ_ROOT_LEN = (CJ_LEN - CJ_A0) / CJ_PANELS;
    public static final double CJ_TAPER_LEN = CJ_H;
    public static final double CJ_H_TIP     = 0.00D;
    public static final double CJ_HW_TIP    = 0.25D;
    public static final double REAR_STAY_SHIFT = 2.00D;
    public static final double REAR_STAY_A1 = CJ_A0 + (CJ_PANELS - 2) * CJ_H - REAR_STAY_SHIFT;
    public static final double REAR_STAY_A2 = CJ_LEN - CJ_H;

    public static final double TROL_MIN = 3.00D;
    public static final double TROL_MAX = JIB_LEN - 1.50D;
    public static final double ROPE_MIN = 1.20D;
    public static final double ROPE_MAX = 64.00D;

    public static final double CABLE_Y = JIB_Y - 0.52D;

    public static final double HOOK_TIP_DROP = 1.05D;

    public static final double CAB_U        = 0.25D;
    public static final double CAB_W        = 2.45D;
    public static final double CAB_HU       = 1.10D;
    public static final double CAB_HW       = 0.95D;
    public static final double CAB_LEAN     = 0.55D;
    public static final double CAB_FLOOR    = JIB_Y - 0.10D;
    public static final double CAB_WALL_TOP = CAB_FLOOR + 1.05D;
    public static final double CAB_ROOF     = CAB_FLOOR + 2.15D;
    public static final double CAB_SILL     = CAB_FLOOR + 0.30D;

    public static final double DOOR_U0 = -0.40D;
    public static final double DOOR_U1 = 0.45D;
    public static final double DOOR_H  = 1.95D;

    public static final double SEAT_U = 0.80D;
    public static final double SEAT_W = CAB_W;
    public static final double RIDER_U = SEAT_U + 0.25D;
    public static final double SEAT_Y = CAB_FLOOR;

    public static final double LADDER_U = 0.36D;
    public static final double TOP_PLAT_Y  = APEX_Y - 2.10D;
    public static final double TOP_PLAT_HW = 0.95D;

    public static double jibHW(double u) {
        if (u <= JIB_U0) {
            return JIB_HW_ROOT;
        }
        if (u < JIB_TAPER45) {
            double t = (u - JIB_U0) / (JIB_TAPER45 - JIB_U0);
            return JIB_HW_ROOT + (JIB_HW_MAIN - JIB_HW_ROOT) * t;
        }
        if (u <= JIB_TAPER30) {
            return JIB_HW_MAIN;
        }
        if (u < JIB_LEN) {
            double t = (u - JIB_TAPER30) / (JIB_LEN - JIB_TAPER30);
            return JIB_HW_MAIN + (JIB_HW_TIP - JIB_HW_MAIN) * t;
        }
        return JIB_HW_TIP;
    }

    public static double jibH(double u) {
        if (u <= JIB_U0) return JIB_H_ROOT;
        if (u < JIB_TAPER45) {
            double s = (u - JIB_U0) / (JIB_TAPER45 - JIB_U0);
            return JIB_H_ROOT + (JIB_H0 - JIB_H_ROOT) * s;
        }
        if (u <= JIB_TAPER30) return JIB_H0;
        double s = Math.min(1.0D, (u - JIB_TAPER30) / (JIB_LEN - JIB_TAPER30));
        return JIB_H0 + (JIB_H_TIP - JIB_H0) * s;
    }

    public static double jibTopY(double u) {
        return JIB_Y + jibH(u);
    }

    public static double cjHW(double a) {
        double s = (a - (CJ_LEN - CJ_TAPER_LEN)) / CJ_TAPER_LEN;
        if (s <= 0.0D) return CJ_HW;
        if (s > 1.0D) s = 1.0D;
        return CJ_HW + (CJ_HW_TIP - CJ_HW) * s;
    }

    public static double cjTopY(double a) {
        final double a0 = CJ_A0;
        if (a <= a0) return JIB_Y + CJ_H_ROOT;
        if (a < a0 + CJ_ROOT_LEN) {
            double r = (a - a0) / CJ_ROOT_LEN;
            return JIB_Y + CJ_H_ROOT + (CJ_H - CJ_H_ROOT) * r;
        }
        double s = (a - (CJ_LEN - CJ_TAPER_LEN)) / CJ_TAPER_LEN;
        if (s <= 0.0D) return JIB_Y + CJ_H;
        if (s > 1.0D) s = 1.0D;
        return JIB_Y + CJ_H + (CJ_H_TIP - CJ_H) * s;
    }
}
