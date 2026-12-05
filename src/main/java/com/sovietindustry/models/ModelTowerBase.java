package com.sovietindustry.models;

import static com.sovietindustry.crane.TowerCraneGeo.*;
import static com.sovietindustry.crane.TowerBaseGeo.*;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * Нижня частина баштового крана (опорна стійка), 5x5 блоків: масивна рама-платформа на опорах, по центру шахта
 * шириною як у скафолда (SCAF_HW), з обох боків і ззаду високі стопки бетонних балластних плит у кліті зі стійок,
 * розкоси від клітей до шахти. Три стінки решітчасті, четверта (вхід) відкрита на всю висоту.
 * Драбина всередині на правій стінці, якщо дивитися від входу всередину.
 *
 * Модель побудована для входу в бік +Z; рендерер повертає її за напрямком блока.
 * Початок координат: центр основи, низ платформи на y = 0.
 */
@SideOnly(Side.CLIENT)
public class ModelTowerBase {

    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");

    /** Той самий сірий, що в бетонних плит противаги верхньої частини. */
    private static final float GR = 0.54F, GG = 0.59F, GB = 0.63F;

    private static final int L_PAINT = 0, L_DARK = 1, L_PLATES = 2, L_COUNT = 3;

    /** Номер ребра шахти, на якому вхід (ребро між кутами 3 і 0, тобто стінка z = +SCAF_HW). */
    private static final int DOOR_EDGE = 3;

    /** Верх кліті навколо стопки плит. */
    private static double cageTop() {
        return stackTop() + 0.25D;
    }

    private int lists = -1;

    public void render(int color) {
        Minecraft mc = Minecraft.getMinecraft();
        if (lists < 0) build();
        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F);
        GL11.glCallList(lists + L_PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(lists + L_PLATES);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_DARK);
    }

    private void build() {
        lists = GLAllocation.generateDisplayLists(L_COUNT);
        for (int i = 0; i < L_COUNT; i++) {
            GL11.glNewList(lists + i, GL11.GL_COMPILE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (i == L_PAINT) paint(t);
            else if (i == L_DARK) dark(t);
            else plates(t);
            t.draw();
            GL11.glEndList();
        }
    }

    // ------------------------------------------------------------------ фарбована частина

    private static void paint(Tessellator t) {
        shaft(t);
        platform(t);
        braces(t);
        topDeck(t);
    }

    /** Настил на верху шахти (скафолд ставиться зверху): люк над драбиною, колізія з TowerBaseGeo.deckBoxes. */
    private static void topDeck(Tessellator t) {
        for (double[] b : deckBoxes(BASE_BLOCKS)) {
            LepGeo.box(t, (b[0] + b[3]) * 0.5D, (b[1] + b[4]) * 0.5D, (b[2] + b[5]) * 0.5D,
                    (b[3] - b[0]) * 0.5D, (b[4] - b[1]) * 0.5D, (b[5] - b[2]) * 0.5D);
        }
    }

    /** Шахта: кутові стійки, пояси на межах блоків, розкоси на трьох стінках (на вході пояси й розкоси пропущені). */
    private static void shaft(Tessellator t) {
        final double h = SCAF_HW, top = BASE_BLOCKS;
        double[] sx = { 1, 1, -1, -1 }, sz = { 1, -1, -1, 1 };
        double[] ys = new double[BASE_BLOCKS + 1];
        ys[0] = BASE_DECK_TOP;
        for (int k = 1; k <= BASE_BLOCKS; k++) ys[k] = k;

        for (int c = 0; c < 4; c++) {
            LepGeo.beam(t, sx[c] * h, ys[0], sz[c] * h, sx[c] * h, top, sz[c] * h, 0.13D);
        }
        for (int k = 0; k <= BASE_BLOCKS; k++) {
            double y = k == 0 ? ys[0] + 0.04D : (k == BASE_BLOCKS ? top - 0.035D : k);
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                if (c == DOOR_EDGE && k > 0) continue; // над входом і в прорізі поясів немає
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k == BASE_BLOCKS) break;
            double y1 = ys[k], y2 = ys[k + 1];
            for (int c = 0; c < 4; c++) {
                if (c == DOOR_EDGE) continue;
                int d = (c + 1) & 3;
                if (((k + c) & 1) == 0) {
                    LepGeo.beam(t, sx[c] * h, y1, sz[c] * h, sx[d] * h, y2, sz[d] * h, 0.06D);
                } else {
                    LepGeo.beam(t, sx[d] * h, y1, sz[d] * h, sx[c] * h, y2, sz[c] * h, 0.06D);
                }
            }
        }
    }

    /** Рама платформи 5x5: периметр, поперечні балки під настилом і суцільний настил. */
    private static void platform(Tessellator t) {
        final double e = BASE_HW - 0.07D, y = 0.18D;
        LepGeo.beam(t,  e, y, -e,  e, y,  e, 0.14D);
        LepGeo.beam(t, -e, y, -e, -e, y,  e, 0.14D);
        LepGeo.beam(t, -e, y, -e,  e, y, -e, 0.14D);
        LepGeo.beam(t, -e, y,  e,  e, y,  e, 0.14D);
        for (int k = -1; k <= 1; k++) {
            LepGeo.beam(t, -e, y, k * 1.25D, e, y, k * 1.25D, 0.12D);
            LepGeo.beam(t, k * 1.25D, y, -e, k * 1.25D, y, e, 0.12D);
        }
        LepGeo.box(t, 0.0D, BASE_DECK_TOP - 0.012D, 0.0D, BASE_HW, 0.012D, BASE_HW);
    }

    /** Розкоси від верху клітей плит до кутових стійок шахти (проходять над плитами). */
    private static void braces(Tessellator t) {
        final double h = SCAF_HW;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, sx * (PLATE_X1 - 0.04D), cageTop(), sz * (PLATE_Z + 0.04D),
                               sx * h, BASE_BLOCKS - 0.25D, sz * h, 0.12D);
            }
        }
    }

    // ------------------------------------------------------------------ темна частина

    private static void dark(Tessellator t) {
        legs(t);
        cages(t);
        ladder(t);
    }

    /** Опорні лапи з п'ятами: по кутах і посередині кожного боку рами. */
    private static void legs(Tessellator t) {
        final double e = BASE_HW - 0.07D;
        double[][] pos = { { e, e }, { e, -e }, { -e, e }, { -e, -e }, { e, 0 }, { -e, 0 }, { 0, e }, { 0, -e } };
        for (double[] p : pos) {
            LepGeo.box(t, p[0], 0.03D, p[1], 0.24D, 0.03D, 0.24D);
            LepGeo.beam(t, p[0], 0.06D, p[1], p[0], 0.12D, p[1], 0.12D);
        }
    }

    /** Клітя з чотирьох стійок і верхньої обв'язки навколо кожної бічної стопки плит. */
    private static void cages(Tessellator t) {
        final double top = cageTop(), zc = PLATE_Z + 0.04D, xa = PLATE_X0 + 0.04D, xb = PLATE_X1 - 0.04D;
        for (int s = -1; s <= 1; s += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, s * xa, BASE_DECK_TOP, sz * zc, s * xa, top, sz * zc, 0.10D);
                LepGeo.beam(t, s * xb, BASE_DECK_TOP, sz * zc, s * xb, top, sz * zc, 0.10D);
                LepGeo.beam(t, s * xa, top, sz * zc, s * xb, top, sz * zc, 0.09D);
            }
            LepGeo.beam(t, s * xa, top, -zc, s * xa, top, zc, 0.09D);
            LepGeo.beam(t, s * xb, top, -zc, s * xb, top, zc, 0.09D);
        }
    }

    /**
     * Драбина на правій стінці (+X), якщо дивитися від входу всередину: дві стійки, щаблі вздовж Z
     * і кронштейни до стінки.
     */
    private static void ladder(Tessellator t) {
        final double xl = SCAF_HW - SCAF_WALL - 0.06D, hw = 0.17D, top = BASE_BLOCKS;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, xl, BASE_DECK_TOP, sg * hw, xl, top, sg * hw, 0.05D);
        }
        for (double y = BASE_DECK_TOP + 0.14D; y < top; y += 0.34D) {
            LepGeo.beam(t, xl, y, -hw, xl, y, hw, 0.035D);
        }
        for (int k = 0; k < BASE_BLOCKS; k++) {
            double y = k + 0.5D;
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, xl, y, sg * hw, SCAF_HW, y, sg * hw, 0.035D);
            }
        }
    }

    // ------------------------------------------------------------------ балластні плити

    /** Масивні стопки бетонних плит: по одній з боків шахти й одна ззаду (вхід вільний). */
    private static void plates(Tessellator t) {
        double cxs = (PLATE_X0 + PLATE_X1) * 0.5D, hxs = (PLATE_X1 - PLATE_X0) * 0.5D;
        double czb = (BACK_Z0 + BACK_Z1) * 0.5D, hzb = (BACK_Z1 - BACK_Z0) * 0.5D;
        for (int i = 0; i < BASE_PLATES; i++) {
            double y = plateY(i), hy = BASE_PLATE_T * 0.5D;
            for (int s = -1; s <= 1; s += 2) {
                LepGeo.boxTiled(t, s * cxs, y, 0.0D, hxs, hy, PLATE_Z, 1.0D);
            }
            LepGeo.boxTiled(t, 0.0D, y, czb, BACK_X, hy, hzb, 1.0D);
        }
    }
}
