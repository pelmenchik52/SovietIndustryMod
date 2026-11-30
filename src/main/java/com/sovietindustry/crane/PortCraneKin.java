package com.sovietindustry.crane;

/**
 * Кінематика стрілової системи портового крана «Альбатрос» (TAKRAF / VEB Kranbau Eberswalde).
 *
 * Схема ланок:
 *   B0   — шарнір п'яти стріли на нижній частині башти
 *   C0   — передній верхній шарнір башти (відтяжка / коромисло C0→J2)
 *   CW0  — задній верхній шарнір башти (окреме балансувальне коромисло противаги CW0→CW)
 *   L0   — шарнір приводу механізму зміни вильоту (поз. 14) на колоні
 *   J1   — головний шарнір з'єднання верху стріли з основою хобота
 *   J2   — верхній шарнір хобота + передній вузол відтяжки
 *   T    — носок хобота (головні блоки вантажного поліспаста)
 *
 * Система координат обертової частини:
 *   u — горизонталь уперед по осі стріли
 *   v — вертикально вгору від рівня верху портала (v = 0 ≡ PLAT)
 *   w — горизонтально впоперек (нуль на осі)
 */
public final class PortCraneKin {

    private PortCraneKin() {}

    /** Висота верху портала (осі ОПК) від низу рейкового блока, у блоках. */
    public static final double PLAT = 13.5D;

    /** Шарнір п'яти стріли B0 на передній грані башти. */
    public static final double B0U =  1.55D;
    public static final double B0V =  4.50D;

    /** Верхній шарнір відтяжки C0 на передньо-верхньому вузлі башти. */
    public static final double C0U = -0.35D;
    public static final double C0V = 14.50D;

    /** Окремий шарнір балансувального важеля противаги на задньо-верхньому вузлі башти. */
    public static final double CW0U = -0.85D;
    public static final double CW0V = 14.85D;

    /** Шарнір механізму зміни вильоту L0 на передній грані башти. */
    public static final double L0U =  0.95D;
    public static final double L0V =  9.00D;

    /** Довжини ланок: стріла, відтяжка, база хобота J1→J2. */
    public static final double LB = 19.50D;
    public static final double LR = 14.85D;
    public static final double LJ =  4.10D;

    /** Положення носка хобота T в локальній системі хобота (уздовж J1→J2 і перпендикулярно). */
    public static final double TIP_A = -10.80D;
    public static final double TIP_B =   3.50D;

    /** Частка довжини стріли B0→J1, де кріпиться тяга механізму зміни вильоту. */
    public static final double BOOM_LUFF_FRAC = 0.35D;

    public static final double THETA_MIN     = 30.0D;
    public static final double THETA_MAX     = 76.0D;
    public static final double THETA_DEFAULT = 54.0D;

    /** Довжина важеля шестигранної противаги від CW0 до центру противаги. */
    public static final double TAIL = 6.50D;

    public static final int J1U = 0, J1V = 1, J2U = 2, J2V = 3, TU = 4, TV = 5, E1U = 6, E1V = 7;

    public static double clampTheta(double theta) {
        return theta < THETA_MIN ? THETA_MIN : (theta > THETA_MAX ? THETA_MAX : theta);
    }

    /**
     * Вирішує положення шарнірів чотириланкового механізму для кута стріли thetaDeg.
     * Повертає {J1u, J1v, J2u, J2v, Tu, Tv, e1u, e1v}.
     */
    public static double[] solve(double thetaDeg) {
        double th  = Math.toRadians(clampTheta(thetaDeg));
        double j1u = B0U + LB * Math.cos(th);
        double j1v = B0V + LB * Math.sin(th);

        double dx = j1u - C0U;
        double dy = j1v - C0V;
        double d  = Math.sqrt(dx * dx + dy * dy);
        double a  = (LR * LR - LJ * LJ + d * d) / (2.0D * d);
        double h  = Math.sqrt(Math.max(0.0D, LR * LR - a * a));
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
        double e2u =  e1v;
        double e2v = -e1u;

        double tu = j1u + TIP_A * e1u + TIP_B * e2u;
        double tv = j1v + TIP_A * e1v + TIP_B * e2v;

        return new double[] { j1u, j1v, j2u, j2v, tu, tv, e1u, e1v };
    }

    /** Точка кріплення тяги механізму зміни вильоту на стрілі {u, v}. */
    public static double[] boomLuffPoint(double[] sol) {
        double mu = B0U + (sol[J1U] - B0U) * BOOM_LUFF_FRAC;
        double mv = B0V + (sol[J1V] - B0V) * BOOM_LUFF_FRAC;
        return new double[] { mu, mv };
    }

    /** Виліт носка хобота від осі обертання, у блоках. */
    public static double reach(double thetaDeg) {
        return solve(thetaDeg)[TU];
    }

    /** Висота носка хобота від низу рейкового блока. */
    public static double tipHeight(double thetaDeg) {
        return PLAT + solve(thetaDeg)[TV];
    }

    public static double minReach() {
        return reach(THETA_MAX);
    }

    public static double maxReach() {
        return reach(THETA_MIN);
    }

    /** Кут стріли для заданого вильоту. */
    public static double thetaForReach(double r) {
        double lo = THETA_MIN, hi = THETA_MAX;
        for (int i = 0; i < 48; i++) {
            double mid = 0.5D * (lo + hi);
            if (reach(mid) > r) lo = mid; else hi = mid;
        }
        return 0.5D * (lo + hi);
    }

    /**
     * Центр шестигранної противаги {u, v} на окремому балансувальному важелі від CW0.
     * На відміну від відтяжки C0→J2, противага рухається незалежно від лінії відтяжки:
     * при великому вильоті (theta = THETA_MIN) хвіст високо підіймається (+42°),
     * при мінімальному вильоті (theta = THETA_MAX) — опускається за башту (-16°).
     */
    public static double[] counterweightEnd(double thetaDeg) {
        double f = (clampTheta(thetaDeg) - THETA_MIN) / (THETA_MAX - THETA_MIN);
        double alpha = Math.toRadians(42.0D - 58.0D * f);
        return new double[] {
            CW0U - Math.cos(alpha) * TAIL,
            CW0V + Math.sin(alpha) * TAIL
        };
    }

    /** Нижній важіль/привідний палець противаги для тяги балансування {u, v}. */
    public static double[] counterweightCrank(double thetaDeg) {
        double f = (clampTheta(thetaDeg) - THETA_MIN) / (THETA_MAX - THETA_MIN);
        double alpha = Math.toRadians(42.0D - 58.0D * f);
        double r = 1.45D;
        return new double[] {
            CW0U - Math.sin(alpha) * r,
            CW0V - Math.cos(alpha) * r
        };
    }
}
