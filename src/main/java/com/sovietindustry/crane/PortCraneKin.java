package com.sovietindustry.crane;

/**
 * Кінематика стріли портового крана (чисте математичне ядро, без залежностей від Minecraft).
 *
 * Механізм взято з реального портального крана типу «Кондор»: чотириланковий важільний механізм.
 * Нерухомою ланкою є колона. На ній два шарніри:
 *   B0 (низ колони, на рівні кабіни): тут закріплена стріла довжиною LB;
 *   C0 (верх колони): тут закріплена оттяжка (балансир) довжиною LR, і її хвіст з іншого боку несе противагу.
 * Верх стріли J1 і верх оттяжки J2 шарнірно з'єднані з хоботом (жорстка ферма J2..T довжиною до гака).
 * Коли стріла піднімається чи опускається, оттяжка тягне хобот, тож кінець хобота T рухається майже по
 * горизонталі (висота змінюється менш ніж на 4 блоки при вильоті від 7 до 27 блоків). Пропорції взято з креслення крана «Кондор».
 *
 * Усі координати у площині стріли: u це відстань уперед від осі повороту, v це висота над платформою
 * (верх портала). Кут theta це кут стріли до горизонталі, у градусах.
 */
public final class PortCraneKin {

    private PortCraneKin() {
    }

    /** Висота верху портала (платформи) над низом рейкового блока. Від неї рахуємо всю надбудову. */
    public static final double PLAT = 11.0D;

    /** Нижній шарнір стріли на колоні. */
    public static final double B0U = 1.472D, B0V = 3.584D;
    /** Верхній шарнір оттяжки на колоні. */
    public static final double C0U = -0.512D, C0V = 12.096D;
    /** Довжини: стріла, оттяжка, ланка хобота між шарнірами J1 і J2. */
    public static final double LB = 17.536D, LR = 13.632D, LJ = 3.622D;
    /** Положення кінця хобота в системі хобота: уздовж J1 до J2 і впоперек (e2 = (e1v, -e1u)). */
    public static final double TIP_A = -9.632D, TIP_B = 3.187D;

    public static final double THETA_MIN = 30.0D;
    public static final double THETA_MAX = 76.0D;
    public static final double THETA_DEFAULT = 54.0D;

    /** Довжина хвоста оттяжки з противагою (за верхнім шарніром колони). */
    public static final double TAIL = 5.6D;

    public static final int J1U = 0, J1V = 1, J2U = 2, J2V = 3, TU = 4, TV = 5, E1U = 6, E1V = 7;

    public static double clampTheta(double theta) {
        return theta < THETA_MIN ? THETA_MIN : (theta > THETA_MAX ? THETA_MAX : theta);
    }

    /**
     * Розв'язок механізму. Повертає {J1u, J1v, J2u, J2v, Tu, Tv, e1u, e1v}, де e1 це одиничний вектор J1 -> J2.
     */
    public static double[] solve(double thetaDeg) {
        double th = Math.toRadians(clampTheta(thetaDeg));
        double j1u = B0U + LB * Math.cos(th);
        double j1v = B0V + LB * Math.sin(th);

        // J2 лежить на колі радіуса LR навколо C0 і на колі радіуса LJ навколо J1; беремо верхню точку перетину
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

    /** Кут стріли для заданого вильоту (виліт зменшується зі зростанням кута), дихотомією. */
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
