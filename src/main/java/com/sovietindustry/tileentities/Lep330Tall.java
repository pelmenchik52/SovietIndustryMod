package com.sovietindustry.tileentities;

/**
 * Геометрія високої перехідної опори 330 кВ (одностовпна ґратчаста вежа із двома траверсами).
 *
 * Пропорції взято з фото: чотиригранна вежа, що звужується вгору, з повною Х-розкіскою на кожній грані;
 * нижня траверса широка, верхня вдвічі коротша; зверху коротка перекладина з двома кріпленнями грозотросів.
 * Три фази: нижня ліва, нижня права й верхня ЛІВА (на правому кінці верхньої траверси гірлянди нема, як на фото).
 * На кожній фазі гірлянда з тією ж кількістю тарілок, що й у проміжної опори 330 кВ (11), а на кінці гірлянди
 * вилка (роздвоєння), що тримає пару проводів.
 *
 * Усі розміри в блоках, початок координат: центр основи. Локальна вісь X це вісь траверс.
 */
public final class Lep330Tall {
    private Lep330Tall() {
    }

    /** Висота колонки dummy-блоків (вежа закінчується рівно на TOP). */
    public static final int HEIGHT = 36;
    /** Верхівка вежі. Вища за проміжну 750 кВ (її верх на 29.2). */
    public static final double TOP = 36.0D;
    /** Скільки блоків ноги йде під землю (фундамент), щоб на схилі опора не висіла в повітрі. */
    public static final double FOOT_DEPTH = 1.0D;

    // ---------------------------------------------------------------- гірлянда й вилка
    /** Кількість тарілок: така сама, як у гірлянди проміжної опори 330 кВ. */
    public static final int DISCS = 11;
    /** Довжина самої гірлянди від ока траверси до нижнього ковпака (як P_STRING_DROP у проміжної 330 кВ). */
    public static final double STRING_DROP = 2.22D;
    /** Ока підвіски під нижнім поясом траверси. */
    public static final double EYE_DROP = 0.12D;
    /** Скільки від нижнього ковпака гірлянди до центру пари затискачів (вилка). */
    public static final double FORK_DROP = 0.75D;
    /** Пара проводів на фазі, відстань між ними вздовж осі траверси. */
    public static final int WIRES_PER_STRING = 2;
    public static final double WIRE_SPACING = 0.40D;

    /** Від нижнього пояса траверси до точки кріплення пари проводів. */
    public static final double MOUNT_DROP = EYE_DROP + STRING_DROP + FORK_DROP;

    // ---------------------------------------------------------------- траверси
    /** Нижня траверса: нижній пояс, виліт до гірлянди, глибина ферми біля стовбура й на кінці. */
    public static final double LOWER_Y = 22.8D;
    public static final double LOWER_HALF = 7.1D;
    public static final double LOWER_ROOT_DEPTH = 1.45D;
    public static final double LOWER_TIP_DEPTH = 0.25D;
    public static final double LOWER_ROOT_Z = 0.70D;
    public static final double LOWER_TIP_Z = 0.26D;

    /** Верхня траверса, симетрична за формою, але гірлянда лише на лівому кінці (-X). */
    public static final double UPPER_Y = 29.3D;
    public static final double UPPER_HALF = 4.1D;
    public static final double UPPER_ROOT_DEPTH = 0.80D;
    public static final double UPPER_TIP_DEPTH = 0.22D;
    public static final double UPPER_ROOT_Z = 0.52D;
    public static final double UPPER_TIP_Z = 0.20D;

    /** Верхня перекладина під грозотроси. */
    public static final double BAR_Y = 35.35D;
    public static final double BAR_HALF = 1.80D;
    public static final double BAR_ROOT_DEPTH = 0.50D;
    public static final double BAR_TIP_DEPTH = 0.12D;
    public static final double BAR_ROOT_Z = 0.30D;
    public static final double BAR_TIP_Z = 0.14D;
    /** Підвіска троса під кінцем перекладини: точка, до якої чіпляється трос. */
    public static final double GROUND_DROP = 0.42D;

    // ---------------------------------------------------------------- стовбур
    /**
     * Ключові точки профілю півширини ніг: {висота, півширина осі ніг}. Знизу 4.2 блока завширшки, на рівні нижньої
     * траверси 2.2, на верхівці 0.76 (відношення основи до висоти 1 : 8.6, як на фото).
     */
    private static final double[][] KEYS = {
        { 0.0D, 2.10D }, { LOWER_Y, 1.08D }, { UPPER_Y, 0.80D }, { BAR_Y, 0.40D }, { TOP, 0.38D }
    };

    /** Півширина квадрата, по кутах якого стоять ноги, на висоті y. */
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

    // ---------------------------------------------------------------- точки кріплення

    /** Нижня ліва, нижня права, верхня ліва. Центр пари проводів, нижче вилки гірлянди. */
    public static double[][] mounts() {
        return new double[][] {
            { -LOWER_HALF, LOWER_Y - MOUNT_DROP, 0.0D },
            {  LOWER_HALF, LOWER_Y - MOUNT_DROP, 0.0D },
            { -UPPER_HALF, UPPER_Y - MOUNT_DROP, 0.0D }
        };
    }

    /** Два грозотроси: кінці верхньої перекладини. */
    public static double[][] ground() {
        double y = BAR_Y - GROUND_DROP;
        return new double[][] {
            { -BAR_HALF, y, 0.0D },
            {  BAR_HALF, y, 0.0D }
        };
    }
}
