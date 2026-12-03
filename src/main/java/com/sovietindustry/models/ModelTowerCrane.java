package com.sovietindustry.models;

import static com.sovietindustry.crane.TowerCraneGeo.*;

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
 * Верхня частина баштового крана КБ-674.
 *
 * Пропорції за референсом: висока мачта-оголовок, довга передня стріла з ОДНІЄЮ розтяжкою, довга контрстріла
 * з ДВОМА розтяжками та бетонними плитами противаги; обидві стріли звужуються до кінців; кабіна збоку.
 * Насадки (ківш, клешня) і вантаж малює TileEntityTowerCraneRenderer: тут лише трос (showHook = false)
 * або трос із гаком (showHook = true).
 */
@SideOnly(Side.CLIENT)
public class ModelTowerCrane {

    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation TEX_CABIN =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");
    private static final ResourceLocation TEX_PANEL =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_panel.png");

    private static final double PANEL_ATLAS = 64.0D;
    private static final double[] UV_CLUSTER = { 0, 0, 32, 16 };
    private static final double[] UV_CASING  = { 48, 0, 64, 16 };

    private static final float GR = 0.54F, GG = 0.59F, GB = 0.63F;

    /** Висота, де прямокутна нижня частина мачти переходить у звужену верхню. */
    private static final double KNEE_Y = JIB_Y + JIB_H0 + 0.30D;
    /** Півширина мачти на вершині. */
    private static final double APEX_HW = 0.20D;
    /** Верх контрстріли. */
    private static final double CJ_TOP = JIB_Y + CJ_H;

    private static final int L_FIXED_GRAY = 0, L_FIXED_DARK = 1, L_ROT_TINT = 2, L_ROT_GRAY = 3,
                             L_ROT_DARK = 4, L_ROT_PANEL = 5, L_GLASS = 6, L_COUNT = 7;

    private int lists = -1;

    /**
     * @param showHook true: малюється гак на кінці троса; false: насадка (її малює рендерер),
     *                 тоді трос закінчується в її провушині.
     */
    public void render(double phi, double trol, double rope, float r, float g, float b, boolean showHook) {
        Minecraft mc = Minecraft.getMinecraft();
        if (lists < 0) build();

        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(lists + L_FIXED_GRAY);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_FIXED_DARK);

        GL11.glPushMatrix();
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);

        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(r, g, b);
        GL11.glCallList(lists + L_ROT_TINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(lists + L_ROT_GRAY);

        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_ROT_DARK);
        drawTrolleyAndHook(trol, rope, showHook);

        mc.renderEngine.bindTexture(TEX_PANEL);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_ROT_PANEL);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(0.78F, 0.92F, 1.0F, 0.42F);
        mc.renderEngine.bindTexture(TEX_CABIN);
        GL11.glDepthMask(false);
        GL11.glCallList(lists + L_GLASS);
        GL11.glDepthMask(true);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_BLEND);

        GL11.glPopMatrix();
    }

    private void build() {
        lists = GLAllocation.generateDisplayLists(L_COUNT);
        for (int i = 0; i < L_COUNT; i++) {
            GL11.glNewList(lists + i, GL11.GL_COMPILE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            switch (i) {
                case L_FIXED_GRAY: fixedGray(t); break;
                case L_FIXED_DARK: fixedDark(t); break;
                case L_ROT_TINT:   rotTint(t);   break;
                case L_ROT_GRAY:   rotGray(t);   break;
                case L_ROT_DARK:   rotDark(t);   break;
                case L_ROT_PANEL:  rotPanel(t);  break;
                case L_GLASS:      glass(t);     break;
                default: break;
            }
            t.draw();
            GL11.glEndList();
        }
    }

    private static void fixedGray(Tessellator t) {
        double o = HATCH_HW, out = 1.0D;
        double mid = (o + out) * 0.5D, half = (out - o) * 0.5D, cy = BASE_H * 0.5D;
        LepGeo.box(t, 0, cy, -mid, out, cy, half);
        LepGeo.box(t, 0, cy,  mid, out, cy, half);
        LepGeo.box(t, -mid, cy, 0, half, cy, o);
        LepGeo.box(t,  mid, cy, 0, half, cy, o);
        cylinder(t, RING_R, BASE_H, RING_TOP, 16);
    }

    private static void fixedDark(Tessellator t) {
        double o = HATCH_HW - 0.03D;
        LepGeo.box(t, 0, 0.07D, 0, o, 0.03D, o);
        LepGeo.box(t, 0, 0.02D, 0, 0.14D, 0.02D, 0.025D);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.box(t, sx * (o - 0.06D), 0.03D, sz * (o - 0.06D), 0.03D, 0.02D, 0.03D);
            }
        }
        cylinder(t, RING_R + 0.07D, 0.80D, 0.92D, 16);
    }

    private static void rotTint(Tessellator t) {
        // поворотна платформа з поручнями
        LepGeo.box(t, 0, 1.15D, 0, 1.6D, 0.15D, 1.2D);
        railing(t);

        // кабіна збоку
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, wt = CAB_WALL_TOP, roof = CAB_ROOF;
        double mid = (fl + wt) * 0.5D, hh = (wt - fl) * 0.5D;
        LepGeo.box(t, cu, fl - 0.15D, cw, hu, 0.15D, hw);
        LepGeo.box(t, cu + hu - 0.04D, mid, cw, 0.04D, hh, hw);
        LepGeo.box(t, cu - hu + 0.04D, mid, cw, 0.04D, hh, hw);
        LepGeo.box(t, cu, mid, cw + hw - 0.04D, hu, hh, 0.04D);
        LepGeo.box(t, cu, mid, cw - hw + 0.04D, hu, hh, 0.04D);
        double pc = (fl + roof) * 0.5D, ph = (roof - fl) * 0.5D;
        for (int su = -1; su <= 1; su += 2) {
            for (int sw = -1; sw <= 1; sw += 2) {
                LepGeo.box(t, cu + su * (hu - 0.05D), pc, cw + sw * (hw - 0.05D), 0.05D, ph, 0.05D);
            }
        }
        LepGeo.box(t, cu, roof + 0.06D, cw, hu + 0.12D, 0.06D, hw + 0.12D);

        // мачта, стріла, контрстріла
        mast(t);
        jibLattice(t, JIB_U0, JIB_LEN, JIB_PANELS, JIB_Y);
        cjLattice(t);

        // оголовок стріли: торцева балка й блок (стріла тут звужена)
        LepGeo.box(t, JIB_LEN + 0.06D, JIB_Y + 0.10D, 0, 0.06D, 0.14D, JIB_HW_TIP + 0.05D);
        LepGeo.box(t, JIB_LEN - 0.20D, JIB_Y + 0.12D, 0, 0.20D, 0.10D, 0.12D);
        // торець контрстріли
        LepGeo.box(t, -CJ_LEN - 0.05D, JIB_Y + 0.10D, 0, 0.05D, 0.14D, CJ_HW_TIP + 0.04D);
        // шапка мачти (блоки розтяжок)
        LepGeo.box(t, 0, APEX_Y + 0.15D, 0, 0.32D, 0.15D, 0.32D);

        // машинне відділення (лебідка) на контрстрілі
        LepGeo.box(t, -3.1D, CJ_TOP + 0.45D, 0, 1.2D, 0.45D, CJ_HW * 0.75D);

        // контрстріла: бокові поручні вздовж пласкої частини (до початку звуження)
        double rt = CJ_TOP + 0.95D, rm = CJ_TOP + 0.50D, rw = CJ_HW + 0.02D, rs = 0.045D;
        double uEnd = -(CJ_LEN - CJ_TAPER_LEN);
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, -2.0D, rt, sg * rw, uEnd, rt, sg * rw, rs);
            LepGeo.beam(t, -2.0D, rm, sg * rw, uEnd, rm, sg * rw, rs);
            for (int k = 0; k <= 7; k++) {
                double u = -2.0D + (uEnd + 2.0D) * k / 7.0D;
                LepGeo.beam(t, u, CJ_TOP, sg * rw, u, rt, sg * rw, rs);
            }
        }
        LepGeo.beam(t, uEnd, rt, -rw, uEnd, rt, rw, rs);
        LepGeo.beam(t, uEnd, rm, -rw, uEnd, rm, rw, rs);

        stays(t);
    }

    /**
     * Розтяжки: ОДНА передня (довга, до стріли приблизно на 57% довжини) і ДВІ задні до різних вузлів
     * контрстріли (на 11 м і на самому кінці).
     */
    private static void stays(Tessellator t) {
        double th = 0.07D;

        double fu = FRONT_STAY_U, fy = jibTopY(fu);
        LepGeo.beam(t, 0, APEX_Y, 0, fu, fy, 0, th);
        LepGeo.box(t, fu, fy + 0.12D, 0, 0.13D, 0.12D, 0.13D);

        double[] ra = { REAR_STAY_A1, REAR_STAY_A2 };
        for (int i = 0; i < ra.length; i++) {
            double ry = cjTopY(ra[i]);
            LepGeo.beam(t, 0, APEX_Y, 0, -ra[i], ry, 0, th);
            LepGeo.box(t, -ra[i], ry + 0.12D, 0, 0.13D, 0.12D, 0.16D);
        }
    }

    private static void rotGray(Tessellator t) {
        // бетонні плити противаги: три стопки уздовж пласкої частини контрстріли (3 + 3 + 2 плити)
        double hwid = CJ_HW * 0.90D;
        double[] pos = { 5.95D, 7.90D, 9.85D };
        int[] cnt = { 3, 3, 2 };
        for (int i = 0; i < pos.length; i++) {
            for (int j = 0; j < cnt[i]; j++) {
                LepGeo.boxTiled(t, -pos[i], CJ_TOP + 0.14D + 0.28D * j, 0, 0.92D, 0.14D, hwid, 2.0D);
            }
        }
    }

    private static void rotDark(Tessellator t) {
        LepGeo.box(t, CAB_U - CAB_HU - 0.02D, CAB_FLOOR + 0.95D, CAB_W, 0.02D, 0.95D, 0.33D);
        LepGeo.box(t, CAB_U + 0.1D, CAB_ROOF + 0.24D, CAB_W + 0.2D, 0.3D, 0.1D, 0.25D);
        // кронштейни під підлогою кабіни: консольні балки від мачти й розкоси до кута мачти
        double ow = CAB_W + CAB_HW - 0.1D, fy = CAB_FLOOR - 0.32D;
        for (int k = -1; k <= 1; k += 2) {
            double bu = CAB_U + k * 0.60D;
            LepGeo.beam(t, bu, fy, TOWER_HW, bu, fy, ow, 0.12D);
            LepGeo.beam(t, bu, fy - 1.60D, TOWER_HW, bu, fy, ow, 0.09D);
        }
        LepGeo.beam(t, CAB_U - 0.60D, fy, ow, CAB_U + 0.60D, fy, ow, 0.10D);
        LepGeo.box(t, SEAT_U, CAB_FLOOR + 0.12D, SEAT_W, 0.06D, 0.12D, 0.06D);
        LepGeo.box(t, SEAT_U, CAB_FLOOR + 0.40D, SEAT_W, 0.25D, 0.05D, 0.25D);
        LepGeo.box(t, SEAT_U - 0.22D, CAB_FLOOR + 0.80D, SEAT_W, 0.04D, 0.30D, 0.24D);
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, 0.45D, CAB_FLOOR + 0.60D, SEAT_W + s * 0.55D, 0.45D, CAB_FLOOR + 0.95D, SEAT_W + s * 0.55D, 0.05D);
            LepGeo.box(t, 0.45D, CAB_FLOOR + 1.0D, SEAT_W + s * 0.55D, 0.05D, 0.05D, 0.05D);
        }
        // антена з сигнальним ліхтарем над шапкою мачти
        LepGeo.beam(t, 0, APEX_Y + 0.3D, 0, 0, APEX_Y + 1.6D, 0, 0.05D);
        LepGeo.box(t, 0, APEX_Y + 1.7D, 0, 0.1D, 0.1D, 0.1D);
        LepGeo.box(t, JIB_LEN + 0.18D, JIB_Y + 0.25D, 0, 0.07D, 0.18D, 0.18D);
        // шафа керування на машинному відділенні
        LepGeo.box(t, -3.1D, CJ_TOP + 0.25D, CJ_HW * 0.75D, 0.45D, 0.20D, 0.04D);
    }

    private static void rotPanel(Tessellator t) {
        LepGeo.boxUV(t, CAB_U + 0.55D, CAB_FLOOR + 0.4D, CAB_W, 0.22D, 0.4D, 0.62D, UV_CASING, PANEL_ATLAS);
        LepGeo.boxUV(t, CAB_U + 0.52D, CAB_FLOOR + 0.83D, CAB_W, 0.17D, 0.02D, 0.5D, UV_CLUSTER, PANEL_ATLAS);
    }

    private static void glass(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double wt = CAB_WALL_TOP, roof = CAB_ROOF;
        double mid = (wt + roof) * 0.5D, hh = (roof - wt) * 0.5D;
        LepGeo.box(t, cu + hu - 0.02D, mid, cw, 0.01D, hh, hw - 0.06D);
        LepGeo.box(t, cu - hu + 0.02D, mid, cw, 0.01D, hh, hw - 0.06D);
        LepGeo.box(t, cu, mid, cw + hw - 0.02D, hu - 0.06D, hh, 0.01D);
        LepGeo.box(t, cu, mid, cw - hw + 0.02D, hu - 0.06D, hh, 0.01D);
    }

    /**
     * Візок і трос. rope — довжина троса від виходу з-під візка (CABLE_Y) до його кінця; кінець троса це
     * провушина насадки, а в разі гака верх гака. Гак: точка торкання вантажу на HOOK_TIP_DROP нижче.
     */
    private static void drawTrolleyAndHook(double trol, double rope, boolean showHook) {
        Tessellator t = Tessellator.instance;
        double hw = jibHW(trol);
        double y = JIB_Y - 0.12D;
        double hookTop = CABLE_Y - rope;

        t.startDrawingQuads();
        LepGeo.box(t, trol, y, 0, 0.6D, 0.16D, hw + 0.22D);
        LepGeo.box(t, trol, y - 0.3D, 0, 0.18D, 0.14D, 0.18D);
        // дві жили троса (запасовка), стягнуті над провушиною
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, trol, CABLE_Y + 0.05D, sg * 0.11D, trol, hookTop, sg * 0.05D, 0.04D);
        }
        if (showHook) {
            LepGeo.box(t, trol, hookTop - 0.3D, 0, 0.24D, 0.3D, 0.24D);
            LepGeo.beam(t, trol, hookTop - 0.6D, 0, trol, hookTop - 0.95D, 0, 0.10D);
            LepGeo.box(t, trol, hookTop - 1.0D, 0, 0.16D, 0.05D, 0.16D);
            LepGeo.box(t, trol + 0.16D, hookTop - 0.90D, 0, 0.05D, 0.10D, 0.06D);
        }
        t.draw();
    }

    /** Півширина мачти: прямокутна до KNEE_Y, вище лінійно звужується до вершини. */
    private static double mastHW(double y) {
        if (y <= KNEE_Y) return TOWER_HW;
        double f = (y - KNEE_Y) / (APEX_Y - KNEE_Y);
        return TOWER_HW + (APEX_HW - TOWER_HW) * f;
    }

    private static void mast(Tessellator t) {
        final int n1 = 3, n2 = 5, n = n1 + n2;
        double[] ys = new double[n + 1];
        for (int i = 0; i <= n1; i++) ys[i] = DECK_TOP + (KNEE_Y - DECK_TOP) * i / n1;
        for (int i = 1; i <= n2; i++) ys[n1 + i] = KNEE_Y + (APEX_Y - KNEE_Y) * i / n2;

        double[] sx = { 1, 1, -1, -1 }, sz = { 1, -1, -1, 1 };
        for (int k = 0; k < n; k++) {
            double h0 = mastHW(ys[k]), h1 = mastHW(ys[k + 1]);
            for (int c = 0; c < 4; c++) {
                LepGeo.beam(t, sx[c] * h0, ys[k], sz[c] * h0, sx[c] * h1, ys[k + 1], sz[c] * h1, 0.13D);
            }
        }
        for (int k = 0; k <= n; k++) {
            double y = ys[k];
            double h = mastHW(y);
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k < n) {
                double y2 = ys[k + 1];
                double h2 = mastHW(y2);
                for (int c = 0; c < 4; c++) {
                    int d = (c + 1) & 3;
                    if (((k + c) & 1) == 0) {
                        LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h2, y2, sz[d] * h2, 0.06D);
                    } else {
                        LepGeo.beam(t, sx[d] * h, y, sz[d] * h, sx[c] * h2, y2, sz[c] * h2, 0.06D);
                    }
                }
            }
        }
    }

    /** Передня стріла: трикутна ферма, висота й ширина звужуються до кінця. */
    private static void jibLattice(Tessellator t, double ua, double ub, int n, double y0) {
        double[] u = new double[n + 1], hw = new double[n + 1], top = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            u[i] = ua + (ub - ua) * i / n;
            hw[i] = jibHW(u[i]);
            top[i] = jibTopY(u[i]);
        }
        for (int i = 0; i < n; i++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, u[i], y0, sg * hw[i], u[i + 1], y0, sg * hw[i + 1], 0.14D);
                if (i % 2 == 0) {
                    LepGeo.beam(t, u[i], y0, sg * hw[i], u[i + 1], top[i + 1], 0, 0.06D);
                } else {
                    LepGeo.beam(t, u[i], top[i], 0, u[i + 1], y0, sg * hw[i + 1], 0.06D);
                }
            }
            LepGeo.beam(t, u[i], top[i], 0, u[i + 1], top[i + 1], 0, 0.14D);
            double sg2 = (i % 2 == 0) ? 1.0D : -1.0D;
            LepGeo.beam(t, u[i], y0, -sg2 * hw[i], u[i + 1], y0, sg2 * hw[i + 1], 0.05D);
        }
        for (int i = 0; i <= n; i++) {
            LepGeo.beam(t, u[i], y0, -hw[i], u[i], y0, hw[i], 0.07D);
            LepGeo.beam(t, u[i], top[i], 0, u[i], y0, -hw[i], 0.06D);
            LepGeo.beam(t, u[i], top[i], 0, u[i], y0, hw[i], 0.06D);
        }
    }

    /** Контрстріла: коробчаста ферма, остання ділянка звужується по висоті й ширині. */
    private static void cjLattice(Tessellator t) {
        final int n = CJ_PANELS;
        final double y0 = JIB_Y, a0 = 0.5D;
        double[] u = new double[n + 1], hw = new double[n + 1], y1 = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = a0 + (CJ_LEN - a0) * i / n;
            u[i] = -a;
            hw[i] = cjHW(a);
            y1[i] = cjTopY(a);
        }
        for (int i = 0; i <= n; i++) {
            LepGeo.beam(t, u[i], y0, -hw[i], u[i], y0, hw[i], 0.07D);
            LepGeo.beam(t, u[i], y1[i], -hw[i], u[i], y1[i], hw[i], 0.07D);
            LepGeo.beam(t, u[i], y0, -hw[i], u[i], y1[i], -hw[i], 0.07D);
            LepGeo.beam(t, u[i], y0, hw[i], u[i], y1[i], hw[i], 0.07D);
            if (i < n) {
                for (int sg = -1; sg <= 1; sg += 2) {
                    LepGeo.beam(t, u[i], y0, sg * hw[i], u[i + 1], y0, sg * hw[i + 1], 0.13D);
                    LepGeo.beam(t, u[i], y1[i], sg * hw[i], u[i + 1], y1[i + 1], sg * hw[i + 1], 0.13D);
                    if (y1[i + 1] - y0 < 0.1D) {
                        continue; // скіс 45° на кінці: верхній пояс сам є розкосом
                    } else if ((i & 1) == 0) {
                        LepGeo.beam(t, u[i], y0, sg * hw[i], u[i + 1], y1[i + 1], sg * hw[i + 1], 0.06D);
                    } else {
                        LepGeo.beam(t, u[i], y1[i], sg * hw[i], u[i + 1], y0, sg * hw[i + 1], 0.06D);
                    }
                }
            }
        }
    }

    private static void railing(Tessellator t) {
        double top = DECK_TOP + 1.0D, hu = 1.55D, hw = 1.15D, th = 0.05D;
        LepGeo.beam(t, hu, top, -hw, hu, top, hw, th);
        LepGeo.beam(t, -hu, top, -hw, -hu, top, hw, th);
        LepGeo.beam(t, -hu, top, -hw, hu, top, -hw, th);
        LepGeo.beam(t, -hu, top, hw, hu, top, hw, th);
        double[][] posts = {
            { hu, -hw }, { hu, 0 }, { hu, hw }, { -hu, -hw }, { -hu, 0 }, { -hu, hw },
            { 0, -hw }, { 0, hw }, { -hu * 0.5D, hw }, { hu * 0.5D, hw } };
        for (int i = 0; i < posts.length; i++) {
            LepGeo.beam(t, posts[i][0], DECK_TOP, posts[i][1], posts[i][0], top, posts[i][1], th);
        }
    }

    private static void cylinder(Tessellator t, double r, double y0, double y1, int n) {
        double[] cx = new double[n], cz = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 2.0D * Math.PI * i / n;
            cx[i] = r * Math.cos(a);
            cz[i] = r * Math.sin(a);
        }
        double h = y1 - y0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double am = 2.0D * Math.PI * (i + 0.5D) / n;
            t.setNormal((float) Math.cos(am), 0.0F, (float) Math.sin(am));
            double u0 = 2.0D * i / n, u1 = 2.0D * (i + 1) / n;
            t.addVertexWithUV(cx[j], y0, cz[j], u1, h);
            t.addVertexWithUV(cx[i], y0, cz[i], u0, h);
            t.addVertexWithUV(cx[i], y1, cz[i], u0, 0);
            t.addVertexWithUV(cx[j], y1, cz[j], u1, 0);
        }
        t.setNormal(0, 1, 0);
        for (int i = 0; i < n; i += 2) {
            int a = i, b = (i + 1) % n, c = (i + 2) % n;
            t.addVertexWithUV(0, y1, 0, 0.5D, 0.5D);
            t.addVertexWithUV(cx[c], y1, cz[c], 0, 1);
            t.addVertexWithUV(cx[b], y1, cz[b], 1, 1);
            t.addVertexWithUV(cx[a], y1, cz[a], 1, 0);
        }
        t.setNormal(0, -1, 0);
        for (int i = 0; i < n; i += 2) {
            int a = i, b = (i + 1) % n, c = (i + 2) % n;
            t.addVertexWithUV(0, y0, 0, 0.5D, 0.5D);
            t.addVertexWithUV(cx[a], y0, cz[a], 1, 0);
            t.addVertexWithUV(cx[b], y0, cz[b], 1, 1);
            t.addVertexWithUV(cx[c], y0, cz[c], 0, 1);
        }
    }
}