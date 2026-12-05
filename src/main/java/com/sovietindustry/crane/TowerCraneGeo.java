package com.sovietindustry.crane;

/**
 * Геометрія верхньої частини баштового крана КБ-674 (1 блок = 1 м).
 * Локальні координати обертової частини:
 *   u — уперед уздовж стріли, v — вгору від основи верхнього блока, w — убік.
 *
 * Пропорції за референсом: висока мачта-оголовок (~1/4 довжини стріли над верхнім поясом), довга передня
 * стріла з ОДНІЄЮ розтяжкою приблизно на 57% довжини, довга контрстріла (~57% передньої) з ДВОМА розтяжками
 * і бетонними плитами противаги. Контрстріла звужується до кінця; передня стріла йде прямою фермою до самого кінця.
 */
public final class TowerCraneGeo {

    private TowerCraneGeo() {}

    public static final double TOWER_HW = 0.85D;

    /** Скафолд під краном: висота в блоках і півширина (2,4 м, як ширина поворотної платформи з поручнями; 3x3 клітинки). */
    public static final int    SCAF_BLOCKS = 3;
    public static final double SCAF_HW     = 1.20D;
    /**
     * Колізія скафолда лежить повністю всередині своїх клітинок (півширина 0,5 = межа блока, як у блока крана):
     * Minecraft перевіряє колізію лише в клітинках, які торкається гравець, тож стінки поза клітинкою
     * пропускали б гравця ззовні й виштовхували назад.
     */
    public static final double SCAF_COL_HW = 0.5D;
    public static final double SCAF_WALL   = 0.06D;
    public static final double HATCH_HW = 0.42D;

    // ---- Нижня частина (опорна стійка з балластними плитами), блок BlockTowerBase ----
    /** Висота шахти опорної стійки в блоках (вхід має ту саму висоту). Скафолд ставиться зверху. */
    public static final int    BASE_BLOCKS   = 3;
    /** Півширина опорної платформи в плані: 2,5 = 5 блоків. */
    public static final double BASE_HW       = 2.50D;
    /** Верх настилу платформи (також висота колізії підлоги). */
    public static final double BASE_DECK_TOP = 0.26D;
    /** Балластні плити: кількість у кожній стопці, товщина однієї плити й зазор між ними. */
    public static final int    BASE_PLATES    = 8;
    public static final double BASE_PLATE_T   = 0.20D;
    public static final double BASE_PLATE_GAP = 0.02D;

    // Опорно-поворотний вузол верхньої частини
    public static final double BASE_H   = 0.25D;
    public static final double RING_R   = 1.15D;
    public static final double RING_TOP = 1.00D;
    public static final double DECK_TOP = 1.30D;

    // Оголовок (мачта). Нижня частина (до KNEE_Y) прямокутна, вище звужується до вершини.
    public static final double JIB_Y  = 5.00D;
    public static final double APEX_Y = 17.00D;

    // Основна стріла (панелі рівні, вузли ферми збігаються з точками звуження):
    //  U0 .. ROOT_END  -> біля мачти верхній пояс спускається до нижнього (1 панель), ширина звужується
    //  ROOT_END .. TAPER30 -> ПРЯМА ферма постійної висоти H0 (верхній пояс горизонтальний)
    //  TAPER30 .. LEN  -> скіс на кінці (2 панелі): верхній пояс спускається до нижнього під ~30°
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

    /** Де єдина передня розтяжка чіпляється до стріли. */
    public static final double FRONT_STAY_U = 0.57D * JIB_LEN;

    // Контрстріла: довга (~57% передньої), з бетонними плитами і двома розтяжками
    /** Початок контрстріли (відстань назад від осі): за гранню мачти, щоб ферма не заходила в мачту. */
    public static final double CJ_A0     = 1.00D;
    public static final int    CJ_PANELS = 10;
    public static final double CJ_H      = 1.80D;
    /** Панель контрстріли дорівнює її висоті, тому скіс 45° на кінці припадає рівно на одну панель. */
    public static final double CJ_LEN    = CJ_A0 + CJ_PANELS * CJ_H;
    public static final double CJ_HW     = 0.60D;
    public static final double CJ_H_ROOT = 0.15D;
    /** Довжина кореневого звуження (1 панель): біля мачти верхній пояс піднімається від нижнього. */
    public static final double CJ_ROOT_LEN = (CJ_LEN - CJ_A0) / CJ_PANELS;
    /** Скіс кінця контрстріли під 45°: довжина скосу = висоті ферми (1 панель), на кінці висота 0. */
    public static final double CJ_TAPER_LEN = CJ_H;
    public static final double CJ_H_TIP     = 0.00D;
    public static final double CJ_HW_TIP    = 0.25D;
    /** Місця кріплення двох задніх розтяжок (відстань від осі назад). */
    /** Перша задня розтяжка: зсунута на 2 блоки ближче до мачти (було CJ_A0 + (CJ_PANELS - 2) * CJ_H). */
    public static final double REAR_STAY_SHIFT = 2.00D;
    public static final double REAR_STAY_A1 = CJ_A0 + (CJ_PANELS - 2) * CJ_H - REAR_STAY_SHIFT;
    public static final double REAR_STAY_A2 = CJ_LEN - CJ_H;

    // Візок і гак
    public static final double TROL_MIN = 3.00D;
    public static final double TROL_MAX = JIB_LEN - 1.50D;
    public static final double ROPE_MIN = 1.20D;
    public static final double ROPE_MAX = 64.00D;

    /** Висота, на якій трос виходить із-під візка. rope відраховується вниз від неї до кінця троса. */
    public static final double CABLE_Y = JIB_Y - 0.52D;

    /** Від кінця троса до точки, де вантаж торкається звичайного гака (як у козлового крана). */
    public static final double HOOK_TIP_DROP = 1.05D;

    // Кабіна збоку (+w). Переднє скло похиле: верх винесений уперед на CAB_LEAN.
    public static final double CAB_U        = 0.25D;
    public static final double CAB_W        = 2.45D;
    public static final double CAB_HU       = 1.10D;
    public static final double CAB_HW       = 0.95D;
    /** Нахил переднього скла: верх винесений уперед на CAB_LEAN відносно низу (скло похиле зверху вниз). */
    public static final double CAB_LEAN     = 0.55D;
    /** Підлога кабіни на рівні нижнього поясу стріл, дах приблизно на рівні верхнього поясу. */
    public static final double CAB_FLOOR    = JIB_Y - 0.10D;
    public static final double CAB_WALL_TOP = CAB_FLOOR + 1.05D;
    public static final double CAB_ROOF     = CAB_FLOOR + 2.15D;
    /** Низ переднього скла (підвіконня еркера). */
    public static final double CAB_SILL     = CAB_FLOOR + 0.30D;

    /** Двері в бік мачти (-w стіна кабіни): діапазон по u і висота. */
    public static final double DOOR_U0 = -0.40D;
    public static final double DOOR_U1 = 0.45D;
    public static final double DOOR_H  = 1.95D;

    public static final double SEAT_U = 0.80D;
    public static final double SEAT_W = CAB_W;
    /** Де стоїть сутність сидіння (позиція гравця): ближче до переднього скла, ніж модель подушки (SEAT_U). */
    public static final double RIDER_U = SEAT_U + 0.25D;
    /** Висота підлоги сидіння (для позиції гравця). */
    public static final double SEAT_Y = CAB_FLOOR;

    /** Драбина від люка до оглядового майданчика: у мачті біля задньої грані (-u), щаблі йдуть уздовж w. */
    public static final double LADDER_U = 0.36D;
    /** Оглядовий майданчик на верхівці мачти. */
    public static final double TOP_PLAT_Y  = APEX_Y - 2.10D;
    public static final double TOP_PLAT_HW = 0.95D;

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

    /** Висота ферми стріли (від нижнього поясу до верхнього) на відстані u. */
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

    /** Висота верхнього поясу стріли на відстані u. */
    public static double jibTopY(double u) {
        return JIB_Y + jibH(u);
    }

    /** Півширина контрстріли на відстані a назад від осі. */
    public static double cjHW(double a) {
        double s = (a - (CJ_LEN - CJ_TAPER_LEN)) / CJ_TAPER_LEN;
        if (s <= 0.0D) return CJ_HW;
        if (s > 1.0D) s = 1.0D;
        return CJ_HW + (CJ_HW_TIP - CJ_HW) * s;
    }

    /** Висота верхнього поясу контрстріли на відстані a назад від осі. */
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
