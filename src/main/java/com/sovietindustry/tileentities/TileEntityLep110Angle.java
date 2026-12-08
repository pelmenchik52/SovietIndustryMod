package com.sovietindustry.tileentities;

import com.sovietindustry.models.ModelLep110Angle;

/**
 * Анкерно-кутова опора 110 кВ (3 фази + трос), підігнана під оновлену модель ModelLep110Angle.
 * Натяжні гірлянди горизонтальні й повертаються в бік кожного проводу.
 */
public class TileEntityLep110Angle extends TileEntityLepPylon {

    /** Базові значення до зсуву моделі (використовуються всередині ModelLep110Angle + H_SHIFT). */
    public static final double LOW_Y = 8.45D;
    public static final double UP_Y = 10.31D;
    public static final double TOP_Y = 13.0D;
    public static final double SECTION_Y = 3.90D;

    /** Реальні висоти в моделі з урахуванням H_SHIFT = 3.0D. */
    public static final double ACTUAL_LOW_Y = LOW_Y + ModelLep110Angle.H_SHIFT;
    public static final double ACTUAL_UP_Y = UP_Y + ModelLep110Angle.H_SHIFT;
    public static final double ACTUAL_TOP_Y = TOP_Y + ModelLep110Angle.H_SHIFT + 1.0D;

    public static final double SHORT_ARM = ModelLep110Angle.ARM_SHORT;
    public static final double LONG_ARM = ModelLep110Angle.ARM_LONG;

    /** Скільки нижче верху траверси висить точка кріплення гірлянди. */
    public static final double MOUNT_DROP = 0.15D;

    // Локальний +X це бік гравця зліва, тому довге плече нижньої траверси (праворуч на ескізі) в -X
    private static final double[][] MOUNTS = {
        {  SHORT_ARM, ACTUAL_LOW_Y - MOUNT_DROP, 0.0D },   // нижня коротка консоль (+2.85)
        { -LONG_ARM,  ACTUAL_LOW_Y - MOUNT_DROP, 0.0D },   // нижня довга консоль   (-3.75)
        { -SHORT_ARM, ACTUAL_UP_Y - MOUNT_DROP,  0.0D }    // верхня консоль        (-2.85)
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

    /** Півширина ніг опори (блоки, від осі) на висоті y. Спільна для моделі й колізії. */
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