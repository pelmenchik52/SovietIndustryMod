package com.sovietindustry.crane;

/**
 * Спільні розміри баштового крана КБ-674/675/676 (верхня частина).
 * 1 блок = 1 м.
 *
 * Локальна система координат обертової частини (як у PortCraneKin):
 *   u — уперед уздовж стріли, v — вгору від НИЗУ блока-люка, w — убік.
 *   Початок (u = 0, w = 0) — центр блока.
 *
 * СЕКЦІЇ БАШТИ (окремі блоки): решітка шириною 2*TOWER_HW = 1.5 блока, шахта з драбиною 1x1
 * по центру. Люк знаходиться в нижній грані цього блока (v = 0).
 */
public final class TowerCraneGeo {

    private TowerCraneGeo() {}

    // ---- сумісність із секціями башти
    public static final double TOWER_HW = 0.75D;
    public static final double HATCH_HW = 0.42D;

    // ---- нерухома опора й опорно-поворотний круг
    public static final double BASE_H   = 0.25D;
    public static final double RING_R   = 0.98D;
    public static final double RING_TOP = 1.00D;
    /** Верх майданчика (підлога кабіни на тому ж рівні). */
    public static final double DECK_TOP = 1.30D;

    // ---- оголовок
    /** Низ нижніх поясів стріли/контрстріли. */
    public static final double JIB_Y  = 4.20D;
    public static final double APEX_Y = 14.20D;

    // ---- стріла (трикутна ферма: два нижніх пояси + верхній)
    public static final double JIB_U0  = 0.50D;
    public static final double JIB_LEN = 26.0D;
    public static final double JIB_HW0 = 0.55D, JIB_HW1 = 0.40D;
    public static final double JIB_H0  = 1.60D, JIB_H1  = 1.00D;
    public static final int    JIB_PANELS = 12;

    // ---- контрстріла (коробчаста ферма)
    public static final double CJ_LEN = 9.7D;
    public static final double CJ_HW  = 0.60D;
    public static final double CJ_H   = 0.90D;
    public static final int    CJ_PANELS = 5;

    // ---- візок і гак
    public static final double TROL_MIN = 2.5D;
    public static final double TROL_MAX = JIB_LEN - 1.5D;
    public static final double ROPE_MIN = 1.2D;
    public static final double ROPE_MAX = 64.0D;

    // ---- кабіна (збоку від башти, +w)
    public static final double CAB_U = 0.20D, CAB_W = 1.75D;
    public static final double CAB_HU = 0.95D, CAB_HW = 0.80D;
    public static final double CAB_WALL_TOP = 2.15D;
    public static final double CAB_ROOF = 3.40D;

    /** Де сидить оператор. */
    public static final double SEAT_U = 0.10D;
    public static final double SEAT_W = CAB_W;

    private static double frac(double u) {
        double s = (u - JIB_U0) / (JIB_LEN - JIB_U0);
        return s < 0.0D ? 0.0D : (s > 1.0D ? 1.0D : s);
    }

    /** Півширина нижніх поясів стріли на відстані u. */
    public static double jibHW(double u) {
        return JIB_HW0 + (JIB_HW1 - JIB_HW0) * frac(u);
    }

    /** Висота верхнього поясу стріли на відстані u. */
    public static double jibTopY(double u) {
        return JIB_Y + JIB_H0 + (JIB_H1 - JIB_H0) * frac(u);
    }
}
