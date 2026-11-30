package com.sovietindustry.crane;

/**
 * Кінематика стріли портового крана типу «Кондор» (VEB Kranbau Eberswalde / TAKRAF).
 *
 * Чотириланковий шарнірний механізм + привід зміни вильоту (рейка/гвинт):
 *   B0 — нижній шарнір стріли на колоні;
 *   C0 — верхній шарнір оттяжки (коромисла) на колоні;
 *   L0 — шарнір кріплення механізму зміни вильоту на середній частині колони;
 *   J1 — шарнір з'єднання верху стріли з хоботом;
 *   J2 — шарнір з'єднання оттяжки з хоботом;
 *   T  — носок хобота (головні блоки вантажного поліспаста).
 *
 * Усі координати у площині стріли (u — уперед від осі повороту, v — вгору від верху портала).
 */
public final class PortCraneKin {

    private PortCraneKin() {
    }

    /** Висота верху портала (опорно-поворотного круга) над низом рейкового блока. */
    public static final double PLAT = 13.5D;

    /** Нижній шарнір стріли на колоні. */
    public static final double B0U = 1.65D, B0V = 4.65D;
    /** Верхній шарнір оттяжки (коромисла) на високій башті колони. */
    public static final double C0U = -0.45D, C0V = 14.85D;
    /** Шарнір кріплення приводу зміни вильоту (поз. 7 на кресленні) на колоні. */
    public static final double L0U = 0.78D, L0V = 9.10D;

    /** Довжини: стріла, оттяжка, ланка хобота між шарнірами J1 і J2. */
    public static final double LB = 19.60D, LR = 15.10D, LJ = 3.95D;
    /** Положення кінця хобота в локальній системі хобота (уздовж J1->J2 і впоперек). */
    public static final double TIP_A = -10.80D, TIP_B = 3.45D;
    /** Частка довжини стріли від B0 до J1, де кріпиться тяга механізму зміни вильоту. */
    public static final double BOOM_LUFF_FRAC = 0.35D;

    public static final double THETA_MIN = 30.0D;
    public static final double THETA_MAX = 76.0D;
    public static final double THETA_DEFAULT = 54.0D;

    /** Довжина хвоста коромисла з противагою (за верхнім шарніром колони). */
    public static final double TAIL = 6.6D;

    public static final int J1U = 0, J1V = 1, J2U = 2, J2V = 3, TU = 4, TV = 5, E1U = 6, E1V = 7;

    public static double clampTheta(double theta) {
        return theta < THETA_MIN ? THETA_MIN : (theta > THETA_MAX ? THETA_MAX : theta);
    }

    /**
     * Розв'язок механізму. Повертає {J1u, J1v, J2u, J2v, Tu, Tv, e1u, e1v}.
     */
    public static double[] solve(double thetaDeg) {
        double th = Math.toRadians(clampTheta(thetaDeg));
        double j1u = B0U + LB * Math.cos(th);
        double j1v = B0V + LB * Math.sin(th);

        // Перетин кіл (C0, LR) та (J1, LJ) для верхнього шарніра хобота J2
        double dx = j1u - C0U;
        double dy = j1v - C0V;
        double d = Math.sqrt(dx * dx + dy * dy);
        double a = (LR * LR - LJ * LJ + d * d) / (2.0D * d);
        double h = Math.sqrt(Math.max(0.0D, LR * LR - a * a));
        double mx = C0U + a * dx / d;
        double my = C0V + a * dy / d;
        double c1u = mx + h * dy / d, c1v = my - h * dx / d;
        double c2u = mx - h * dy / d, c2v = my + h * dx / d;

        double j2u, j2v;
        if (c1v >= c2v) {
            j2u = c1u;
            j2v = c1v;
        } else {
            j2u = c2u;
            j2v = c2v;
        }

        double e1u = (j2u - j1u) / LJ;
        double e1v = (j2v - j1v) / LJ;
        double e2u = e1v;
        double e2v = -e1u;
        double tu = j1u + TIP_A * e1u + TIP_B * e2u;
        double tv = j1v + TIP_A * e1v + TIP_B * e2v;
        return new double[] { j1u, j1v, j2u, j2v, tu, tv, e1u, e1v };
    }

    /** Точка кріплення механізму зміни вильоту на самій стрілі {u, v}. */
    public static double[] boomLuffPoint(double[] sol) {
        double mu = B0U + (sol[J1U] - B0U) * BOOM_LUFF_FRAC;
        double mv = B0V + (sol[J1V] - B0V) * BOOM_LUFF_FRAC;
        return new double[] { mu, mv };
    }

    /** Виліт гака від осі повороту, у блоках. */
    public static double reach(double thetaDeg) {
        return solve(thetaDeg)[TU];
    }

    /** Висота кінця хобота над низом рейкового блока. */
    public static double tipHeight(double thetaDeg) {
        return PLAT + solve(thetaDeg)[TV];
    }

    public static double minReach() {
        return reach(THETA_MAX);
    }

    public static double maxReach() {
        return reach(THETA_MIN);
    }

    /** Кут стріли для заданого вильоту (дихотомією). */
    public static double thetaForReach(double r) {
        double lo = THETA_MIN;
        double hi = THETA_MAX;
        for (int i = 0; i < 40; i++) {
            double mid = 0.5D * (lo + hi);
            if (reach(mid) > r) lo = mid; else hi = mid;
        }
        return 0.5D * (lo + hi);
    }

    /** Кінець хвоста оттяжки (центр противаги) у площині стріли: {u, v}. */
    public static double[] tailEnd(double[] sol) {
        double ru = sol[J2U] - C0U;
        double rv = sol[J2V] - C0V;
        double l = Math.sqrt(ru * ru + rv * rv);
        return new double[] { C0U - ru / l * TAIL, C0V - rv / l * TAIL };
    }
}