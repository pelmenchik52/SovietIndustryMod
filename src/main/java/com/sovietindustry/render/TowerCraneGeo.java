package com.sovietindustry.crane;

/**
 * Геометрія верхньої частини баштового крана КБ-676 (1 блок = 1 м).
 * Локальні координати обертової частини:
 *   u — уперед уздовж стріли, v — вгору від основи верхнього блока, w — убік.
 */
public final class TowerCraneGeo {

    private TowerCraneGeo() {}

    public static final double TOWER_HW = 0.75D;
    public static final double HATCH_HW = 0.42D;

    // Опорно-поворотний вузол верхньої частини
    public static final double BASE_H   = 0.25D;
    public static final double RING_R   = 0.98D;
    public static final double RING_TOP = 1.00D;
    public static final double DECK_TOP = 1.30D;

    // Оголовок (мачта)
    public static final double JIB_Y  = 4.20D;
    public static final double APEX_Y = 14.20D;

    // Основна стріла:
    // 0.50 .. 2.35  -> звуження від ширшої кореневої частини до робочої ферми
    // 2.35 .. 23.20 -> основна ферма стріли
    // 23.20 .. 26.00 -> звуження до оголовка стріли
    public static final double JIB_U0      = 0.50D;
    public static final double JIB_TAPER45 = 2.35D;
    public static final double JIB_TAPER30 = 23.20D;
    public static final double JIB_LEN     = 26.00D;

    public static final double JIB_HW_ROOT = 0.85D;
    public static final double JIB_HW_MAIN = 0.52D;
    public static final double JIB_HW_TIP  = 0.24D;

    public static final double JIB_H0 = 1.55D;
    public static final double JIB_H1 = 0.90D;
    public static final int    JIB_PANELS = 16;

    // Контрстріла (вужча за основну стрілу, з противагою)
    public static final double CJ_LEN    = 9.70D;
    public static final double CJ_HW     = 0.42D;
    public static final double CJ_H      = 0.85D;
    public static final int    CJ_PANELS = 5;

    // Візок і гак
    public static final double TROL_MIN = 2.50D;
    public static final double TROL_MAX = JIB_LEN - 1.50D;
    public static final double ROPE_MIN = 1.20D;
    public static final double ROPE_MAX = 64.00D;

    // Кабіна збоку (+w)
    public static final double CAB_U        = 0.20D;
    public static final double CAB_W        = 1.75D;
    public static final double CAB_HU       = 0.95D;
    public static final double CAB_HW       = 0.80D;
    public static final double CAB_WALL_TOP = 2.15D;
    public static final double CAB_ROOF     = 3.40D;

    public static final double SEAT_U = 0.10D;
    public static final double SEAT_W = CAB_W;

    /** Півширина нижніх поясів стріли зі звуженням від кореня і на кінці. */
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

    /** Висота верхнього поясу стріли на відстані u. */
    public static double jibTopY(double u) {
        double s = (u - JIB_U0) / (JIB_LEN - JIB_U0);
        if (s < 0.0D) s = 0.0D;
        if (s > 1.0D) s = 1.0D;
        return JIB_Y + JIB_H0 + (JIB_H1 - JIB_H0) * s;
    }
}