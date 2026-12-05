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
 * Пропорції за референсом: висока мачта-оголовок з оглядовим майданчиком, довга передня стріла з ОДНІЄЮ
 * розтяжкою, довга контрстріла з ДВОМА розтяжками, 1-2 бетонні плити, підвішені знизу до контрстріли,
 * та платформа з двигуном і барабаном лебідки на її кінці. Кабіна збоку з виносним переднім склом (еркер),
 * дверима в бік мачти й драбиною від люка в основі через мачту до дверей і далі до оглядової вишки.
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

    /** Бетонні плити противаги (2 шт.), підвішені знизу до контрстріли: відстань осі плити від осі крана назад. */
    private static final double[] SLAB_A = { 8.00D, 10.80D };
    private static final double SLAB_HX = 1.15D, SLAB_HY = 0.32D, SLAB_HZ = 0.74D;
    private static final double SLAB_Y = JIB_Y - 0.98D;

    /** Мале праве вікно кабіни. */
    private static final double WIN_X0 = CAB_U - 0.55D, WIN_X1 = CAB_U + 0.35D;
    private static final double WIN_Y0 = CAB_WALL_TOP + 0.12D, WIN_Y1 = CAB_ROOF - 0.15D;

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
        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(1.0F, 0.80F, 0.08F);
        drawTrolley(trol);
        GL11.glColor3f(GR, GG, GB);
        drawRope(trol, rope);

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
        double o = HATCH_HW, out = SCAF_HW; // опорна плита впритул по ширині скафолда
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
        cylinder(t, RING_R + 0.05D, 0.80D, 0.92D, 16);
    }

    private static void rotTint(Tessellator t) {
        // поворотна платформа з люком посередині й поручнями
        double h = HATCH_HW - 0.02D, du = 1.6D, dw = 1.2D;
        LepGeo.box(t, -(du + h) * 0.5D, 1.15D, 0, (du - h) * 0.5D, 0.15D, dw);
        LepGeo.box(t,  (du + h) * 0.5D, 1.15D, 0, (du - h) * 0.5D, 0.15D, dw);
        LepGeo.box(t, 0, 1.15D, -(dw + h) * 0.5D, h, 0.15D, (dw - h) * 0.5D);
        LepGeo.box(t, 0, 1.15D,  (dw + h) * 0.5D, h, 0.15D, (dw - h) * 0.5D);
        railing(t);

        cabTint(t);

        // мачта, стріла, контрстріла
        mast(t);
        jibLattice(t, JIB_U0, JIB_LEN, JIB_PANELS, JIB_Y);
        cjLattice(t);
        mastLinks(t);

        // оголовок стріли: торцева балка й блок (стріла тут звужена)
        LepGeo.box(t, JIB_LEN + 0.06D, JIB_Y + 0.10D, 0, 0.06D, 0.14D, JIB_HW_TIP + 0.05D);
        LepGeo.box(t, JIB_LEN - 0.20D, JIB_Y + 0.12D, 0, 0.20D, 0.10D, 0.12D);
        // торець контрстріли
        LepGeo.box(t, -CJ_LEN - 0.05D, JIB_Y + 0.10D, 0, 0.05D, 0.14D, CJ_HW_TIP + 0.04D);
        // шапка мачти (блоки розтяжок) і щоки ролика
        LepGeo.box(t, 0, APEX_Y + 0.15D, 0, 0.32D, 0.15D, 0.32D);
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.box(t, 0, (APEX_Y + 0.30D + ROLL_Y + ROLL_R * 0.6D) * 0.5D, sg * 0.20D, 0.30D, (ROLL_Y + ROLL_R * 0.6D - APEX_Y - 0.30D) * 0.5D, 0.03D);
        }

        winchTint(t);
        stays(t);
    }

    /**
     * Розтяжки: ОДНА передня (довга, до стріли приблизно на 57% довжини) і ДВІ задні до різних вузлів
     * контрстріли.
     */
    private static void stays(Tessellator t) {
        double fu = FRONT_STAY_U, fy = jibTopY(fu);
        ironStay(t, 0, APEX_Y, fu, fy);
        LepGeo.box(t, fu, fy + 0.14D, 0, 0.16D, 0.14D, 0.30D);

        double ry = cjTopY(REAR_STAY_A1);
        ironStay(t, 0, APEX_Y, -REAR_STAY_A1, ry);
        LepGeo.box(t, -REAR_STAY_A1, ry + 0.14D, 0, 0.16D, 0.14D, 0.30D);
    }

    /** Точка на прямій (u1,y1)-(u2,y2) на відстані s від кінця 2; повертає {u, y}. */
    private static double[] along(double u1, double y1, double u2, double y2, double s) {
        double dx = u2 - u1, dy = y2 - y1, l = Math.sqrt(dx * dx + dy * dy);
        return new double[] { u2 - dx / l * s, y2 - dy / l * s };
    }

    /** Товсті секції з вушками: біля стріли (1,5 м) і дві проміжні; координати від кінця біля стріли. */
    private static double[][] stayPieces(double len) {
        return new double[][] { { 0.0D, 1.5D }, { 0.34D * len - 0.6D, 0.34D * len + 0.6D },
                                { 0.64D * len - 0.6D, 0.64D * len + 0.6D } };
    }

    /**
     * Тяга: тонкий суцільний залізний стрижень і кілька ГРУБШИХ секцій з вушками (шарнірні ланки), як на кресленні.
     */
    private static void ironStay(Tessellator t, double u1, double y1, double u2, double y2) {
        double len = Math.sqrt((u2 - u1) * (u2 - u1) + (y2 - y1) * (y2 - y1));
        LepGeo.beam(t, u1, y1, 0, u2, y2, 0, 0.13D);
        double[][] pc = stayPieces(len);
        for (int i = 0; i < pc.length; i++) {
            double[] p0 = along(u1, y1, u2, y2, pc[i][0]), p1 = along(u1, y1, u2, y2, pc[i][1]);
            LepGeo.beam(t, p0[0], p0[1], 0, p1[0], p1[1], 0, 0.30D);
            if (pc[i][0] > 0.1D) {
                double[] f = along(u1, y1, u2, y2, pc[i][0] - 0.32D);
                for (int sg = -1; sg <= 1; sg += 2) LepGeo.beam(t, p0[0], p0[1], sg * 0.12D, f[0], f[1], sg * 0.12D, 0.07D);
            }
            double[] f2 = along(u1, y1, u2, y2, pc[i][1] + 0.32D);
            for (int sg = -1; sg <= 1; sg += 2) LepGeo.beam(t, p1[0], p1[1], sg * 0.12D, f2[0], f2[1], sg * 0.12D, 0.07D);
        }
    }

    /** Штирі у вушках секцій (темні). */
    private static void stayPins(Tessellator t) {
        double[][][] st = {
            { { 0, APEX_Y }, { FRONT_STAY_U, jibTopY(FRONT_STAY_U) } },
            { { 0, APEX_Y }, { -REAR_STAY_A1, cjTopY(REAR_STAY_A1) } } };
        for (int i = 0; i < 2; i++) {
            double[] a = st[i][0], b = st[i][1];
            double len = Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1]));
            double[][] pc = stayPieces(len);
            for (int k = 0; k < pc.length; k++) {
                double s0 = pc[k][0] > 0.1D ? pc[k][0] - 0.20D : 0.18D, s1 = pc[k][1] + 0.20D;
                double[] q1 = along(a[0], a[1], b[0], b[1], s0), q2 = along(a[0], a[1], b[0], b[1], s1);
                LepGeo.beam(t, q1[0], q1[1], -0.22D, q1[0], q1[1], 0.22D, 0.09D);
                LepGeo.beam(t, q2[0], q2[1], -0.22D, q2[0], q2[1], 0.22D, 0.09D);
            }
        }
    }

    /** Кабіна (фарбована частина): підлога, стіни, двері, стійки, дах, похиле переднє скло, ферма-підпора. */
    private static void cabTint(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, wt = CAB_WALL_TOP, roof = CAB_ROOF, sill = CAB_SILL;
        double back = cu - hu, front = cu + hu, top = front + CAB_LEAN;
        double mid = (fl + wt) * 0.5D, hh = (wt - fl) * 0.5D;

        // підлога кабіни
        LepGeo.box(t, cu, fl - 0.15D, cw, hu, 0.15D, hw);
        // задня стіна й бічні нижні стіни
        LepGeo.box(t, back + 0.04D, (fl + roof) * 0.5D, cw, 0.04D, (roof - fl) * 0.5D, hw);
        LepGeo.box(t, cu, mid, cw + hw - 0.04D, hu, hh, 0.04D);
        LepGeo.box(t, cu, mid, cw - hw + 0.04D, hu, hh, 0.04D);
        // права стіна над нижньою частиною: глуха з малим вікном
        double wr = cw + hw - 0.04D, ym = (wt + roof) * 0.5D, yh = (roof - wt) * 0.5D;
        LepGeo.box(t, (back + WIN_X0) * 0.5D, ym, wr, (WIN_X0 - back) * 0.5D, yh, 0.04D);
        LepGeo.box(t, (WIN_X1 + front) * 0.5D, ym, wr, (front - WIN_X1) * 0.5D, yh, 0.04D);
        LepGeo.box(t, (WIN_X0 + WIN_X1) * 0.5D, (wt + WIN_Y0) * 0.5D, wr, (WIN_X1 - WIN_X0) * 0.5D, (WIN_Y0 - wt) * 0.5D, 0.04D);
        LepGeo.box(t, (WIN_X0 + WIN_X1) * 0.5D, (WIN_Y1 + roof) * 0.5D, wr, (WIN_X1 - WIN_X0) * 0.5D, (roof - WIN_Y1) * 0.5D, 0.04D);
        // низька передня стінка до підвіконня
        LepGeo.box(t, front - 0.04D, (fl + sill) * 0.5D, cw, 0.04D, (sill - fl) * 0.5D, hw);

        // стійки: задні вертикальні й передні похилі (верх уперед); середньої стійки нема, щоб було видно
        double pc = (fl + roof) * 0.5D, ph = (roof - fl) * 0.5D;
        for (int sw = -1; sw <= 1; sw += 2) {
            double w = cw + sw * (hw - 0.05D);
            LepGeo.box(t, back + 0.05D, pc, w, 0.05D, ph, 0.05D);
            LepGeo.box(t, front, pc, w, 0.05D, ph, 0.05D);
            LepGeo.beam(t, front, sill, w, top, roof, w, 0.08D);
        }
        // верхня й нижня поперечини похилого скла
        LepGeo.beam(t, top, roof - 0.03D, cw - hw + 0.05D, top, roof - 0.03D, cw + hw - 0.05D, 0.07D);
        LepGeo.box(t, front, sill, cw, 0.04D, 0.04D, hw - 0.05D);

        // дах із козирком над похилим склом
        LepGeo.box(t, (back + top) * 0.5D, roof + 0.06D, cw, (top - back) * 0.5D, 0.06D, hw);

        // двері на стіні, зверненій до мачти: полотно, перемичка над ними
        double wd = cw - hw, du0 = DOOR_U0, du1 = DOOR_U1, dm = (du0 + du1) * 0.5D, dh = (du1 - du0) * 0.5D;
        LepGeo.box(t, dm, fl + DOOR_H * 0.5D, wd - 0.025D, dh, DOOR_H * 0.5D, 0.025D);
        LepGeo.box(t, dm, (fl + DOOR_H + roof) * 0.5D - 0.02D, wd + 0.04D, dh + 0.02D, (roof - fl - DOOR_H) * 0.5D + 0.04D, 0.04D);

        cabSupport(t, 1, CAB_U, CAB_HU, CAB_W, CAB_HW);
        cabSupport(t, -1, MR_CU, MR_HU, CAB_W, MR_HW);
        machRoom(t);
    }

    /**
     * Опора кабіни на шпалах: поперечні балки-шпали (вздовж w) від мачти до зовнішнього краю підлоги: лише дві на кабіну, на кутових стійках мачти.
     * Підлога спирається прямо на шпали, жодних трикутних клинів і поздовжніх лежнів.
     * ws = +1 для кабіни, -1 для машинного відділення.
     */
    private static void cabSupport(Tessellator t, int ws, double cu, double hu, double wc, double hwid) {
        double u0 = cu - hu, u1 = cu + hu;
        double wm = ws * (TOWER_HW - 0.05D), wo = ws * (wc + hwid);
        double wMid = (wm + wo) * 0.5D, wHalf = Math.abs(wo - wm) * 0.5D;
        double slTop = CAB_FLOOR - 0.30D;           // низ підлоги кабіни
        double slH = 0.12D, slHU = 0.16D;           // півтовщина й піввисота шпали
        double slY = slTop - slH;
        // дві шпали стоять рівно на кутових стійках мачти (u = ±TOWER_HW) і входять у них з боку мачти,
        // тому примикають до риштування, а не висять у повітрі
        LepGeo.box(t, -TOWER_HW, slY, wMid, slHU, slH, wHalf);
        LepGeo.box(t,  TOWER_HW, slY, wMid, slHU, slH, wHalf);
    }

    /** Машинне відділення (релейний блок) навпроти кабіни: більше за кабіну. */
    private static final double MR_CU = 0.0D, MR_HU = 1.45D, MR_HW = 1.25D;
    private static final double MR_TOP = CAB_ROOF + 0.45D;

    private static void machRoom(Tessellator t) {
        double cu = MR_CU, cw = -CAB_W, hu = MR_HU, hw = MR_HW;
        double fl = CAB_FLOOR, top = MR_TOP;
        double mid = (fl + top) * 0.5D, hh = (top - fl) * 0.5D;
        LepGeo.box(t, cu, fl - 0.15D, cw, hu, 0.15D, hw);
        LepGeo.box(t, cu, mid, cw, hu, hh, hw);
        LepGeo.box(t, cu, top + 0.06D, cw, hu, 0.06D, hw);
        LepGeo.box(t, cu - 0.4D, top + 0.30D, cw, 0.55D, 0.18D, 0.40D);
    }

    private static void machRoomDark(Tessellator t) {
        double cu = MR_CU, cw = -CAB_W, hw = MR_HW;
        double fl = CAB_FLOOR;
        for (int k = 0; k < 8; k++) {
            LepGeo.box(t, cu, fl + 0.55D + k * 0.26D, cw - hw - 0.012D, 0.90D, 0.05D, 0.012D);
        }
        LepGeo.box(t, cu + 0.35D, fl + 1.05D, cw + hw + 0.012D, 0.45D, 1.05D, 0.012D);
        double vt = MR_TOP;
        for (int k = 0; k < 4; k++) {
            LepGeo.box(t, cu - 0.4D, vt + 0.32D, cw + (k - 1.5D) * 0.2D, 0.56D, 0.03D, 0.03D);
        }
    }

    private static void rotGray(Tessellator t) {
        // 1-2 бетонні плити, підвішені під контрстрілою (тримачі й тяги малює rotDark)
        for (int i = 0; i < SLAB_A.length; i++) {
            LepGeo.boxTiled(t, -SLAB_A[i], SLAB_Y, 0, SLAB_HX, SLAB_HY, SLAB_HZ, 2.0D);
        }

        // оглядовий майданчик на верхівці мачти
        double y = TOP_PLAT_Y, ph = TOP_PLAT_HW, ty = y - 0.05D;
        double uc = ladU(TOP_PLAT_Y), hu = 0.26D, hwHole = 0.30D;
        double uA = uc - hu, uB = uc + hu;
        LepGeo.box(t, (ph + uB) * 0.5D, ty, 0, (ph - uB) * 0.5D, 0.05D, ph);
        LepGeo.box(t, (uA - ph) * 0.5D, ty, 0, (uA + ph) * 0.5D, 0.05D, ph);
        LepGeo.box(t, uc, ty, (hwHole + ph) * 0.5D, hu, 0.05D, (ph - hwHole) * 0.5D);
        LepGeo.box(t, uc, ty, -(hwHole + ph) * 0.5D, hu, 0.05D, (ph - hwHole) * 0.5D);
        // бортик по периметру
        LepGeo.box(t,  ph - 0.03D, y + 0.07D, 0, 0.03D, 0.07D, ph);
        LepGeo.box(t, -ph + 0.03D, y + 0.07D, 0, 0.03D, 0.07D, ph);
        LepGeo.box(t, 0, y + 0.07D,  ph - 0.03D, ph, 0.07D, 0.03D);
        LepGeo.box(t, 0, y + 0.07D, -ph + 0.03D, ph, 0.07D, 0.03D);
        // розкоси під майданчиком: від кутових стійок мачти до кутів майданчика
        double yb = y - 1.55D, hb = mastHW(yb);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, sx * hb, yb, sz * hb, sx * (ph - 0.06D), y - 0.10D, sz * (ph - 0.06D), 0.09D);
            }
        }
        // майданчик переходу між мачтою й дверима кабіни (ґратчаста підлога)
        double lu0 = DOOR_U0 - 0.12D, lu1 = DOOR_U1 + 0.12D, lw0 = TOWER_HW - 0.10D, lw1 = CAB_W - CAB_HW + 0.02D;
        LepGeo.box(t, (lu0 + lu1) * 0.5D, CAB_FLOOR - 0.15D, (lw0 + lw1) * 0.5D, (lu1 - lu0) * 0.5D, 0.15D, (lw1 - lw0) * 0.5D);
    }

    private static void rotDark(Tessellator t) {
        cabDark(t);
        machRoomDark(t);
        stayPins(t);
        roller(t);
        ladderAndRails(t);
        winchDark(t);

        // ролик на верхівці мачти (куди йде трос лебідки) — малює roller(t)
        LepGeo.box(t, JIB_LEN + 0.18D, JIB_Y + 0.25D, 0, 0.07D, 0.18D, 0.18D);

        // кріплення плит: траверси під нижніми поясами й чотири тяги на кожну плиту
        double top = SLAB_Y + SLAB_HY;
        for (int i = 0; i < SLAB_A.length; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                double u = -SLAB_A[i] + sx * (SLAB_HX - 0.30D);
                LepGeo.box(t, u, JIB_Y - 0.20D, 0, 0.09D, 0.07D, CJ_HW + 0.20D);
                for (int sz = -1; sz <= 1; sz += 2) {
                    LepGeo.beam(t, u, JIB_Y - 0.20D, sz * (CJ_HW + 0.14D), u, top + 0.02D, sz * (CJ_HW + 0.14D), 0.07D);
                    LepGeo.box(t, u, top + 0.03D, sz * (CJ_HW + 0.14D), 0.11D, 0.03D, 0.11D);
                }
            }
            LepGeo.box(t, -SLAB_A[i], top + 0.02D, 0, SLAB_HX - 0.15D, 0.02D, 0.10D);
        }
    }

    private static void cabDark(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, roof = CAB_ROOF;

        // антена-ліхтар на даху
        LepGeo.box(t, cu + 0.1D, roof + 0.24D, cw + 0.2D, 0.3D, 0.1D, 0.25D);

        // двері: рама, ручка, петлі
        double wd = cw - hw - 0.04D, du0 = DOOR_U0, du1 = DOOR_U1;
        double dm = (du0 + du1) * 0.5D, dh = (du1 - du0) * 0.5D;
        LepGeo.box(t, du0 - 0.03D, fl + DOOR_H * 0.5D, wd, 0.03D, DOOR_H * 0.5D, 0.035D);
        LepGeo.box(t, du1 + 0.03D, fl + DOOR_H * 0.5D, wd, 0.03D, DOOR_H * 0.5D, 0.035D);
        LepGeo.box(t, dm, fl + DOOR_H + 0.03D, wd, dh + 0.06D, 0.03D, 0.035D);
        LepGeo.box(t, du1 - 0.12D, fl + 1.00D, wd - 0.03D, 0.06D, 0.02D, 0.03D);
        for (int k = 0; k < 2; k++) {
            LepGeo.box(t, du0 + 0.02D, fl + 0.35D + 1.20D * k, wd - 0.02D, 0.03D, 0.07D, 0.03D);
        }

        // сидіння оператора
        LepGeo.box(t, SEAT_U, fl + 0.12D, SEAT_W, 0.06D, 0.12D, 0.06D);
        LepGeo.box(t, SEAT_U, fl + 0.40D, SEAT_W, 0.25D, 0.05D, 0.25D);
        LepGeo.box(t, SEAT_U - 0.22D, fl + 0.80D, SEAT_W, 0.04D, 0.30D, 0.24D);
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, SEAT_U + 0.25D, fl + 0.60D, SEAT_W + s * 0.55D, SEAT_U + 0.25D, fl + 0.95D, SEAT_W + s * 0.55D, 0.05D);
            LepGeo.box(t, SEAT_U + 0.25D, fl + 1.0D, SEAT_W + s * 0.55D, 0.05D, 0.05D, 0.05D);
        }

        // майданчик переходу: поручні з обох боків і перекладина біля дверей
        double lu0 = DOOR_U0 - 0.12D, lu1 = DOOR_U1 + 0.12D, lw0 = TOWER_HW - 0.05D, lw1 = cw - hw;
        for (int e = 0; e < 2; e++) {
            double u = e == 0 ? lu0 : lu1;
            LepGeo.beam(t, u, fl + 1.00D, lw0, u, fl + 1.00D, lw1, 0.045D);
            LepGeo.beam(t, u, fl + 0.50D, lw0, u, fl + 0.50D, lw1, 0.04D);
            for (int k = 0; k <= 2; k++) {
                double w = lw0 + (lw1 - lw0) * k / 2.0D;
                LepGeo.beam(t, u, fl, w, u, fl + 1.00D, w, 0.045D);
            }
        }
    }

    /**
     * Драбина від люка в основі: вертикальна всередині мачти, далі вздовж її звуженої грані (+w) до оглядового
     * майданчика. На рівні дверей кабіни вихід на майданчик переходу, вище драбина йде далі.
     */
    private static double ladU(double y) {
        return -Math.min(LADDER_U, mastHW(y) - 0.13D);
    }

    /** Висоти горизонтальних поясів мачти (там, де є що чіпляти кронштейнам). */
    private static double[] mastLevels() {
        final int n1 = 3, n2 = 5;
        double[] ys = new double[n1 + n2 + 1];
        for (int i = 0; i <= n1; i++) ys[i] = DECK_TOP + (KNEE_Y - DECK_TOP) * i / n1;
        for (int i = 1; i <= n2; i++) ys[n1 + i] = KNEE_Y + (APEX_Y - KNEE_Y) * i / n2;
        return ys;
    }

    private static void ladderAndRails(Tessellator t) {
        double y0 = 0.25D, y1 = TOP_PLAT_Y + 1.05D, hw = 0.17D;
        // щаблі вздовж w
        for (double y = y0 + 0.15D; y < y1; y += 0.34D) {
            double u = ladU(y);
            LepGeo.beam(t, u, y, -hw, u, y, hw, 0.035D);
        }
        // стійки драбини повторюють звуження мачти
        double step = 0.75D;
        for (int sg = -1; sg <= 1; sg += 2) {
            double ya = y0;
            while (ya < y1 - 1.0E-6D) {
                double yb = Math.min(y1, ya + step);
                LepGeo.beam(t, ladU(ya), ya, sg * hw, ladU(yb), yb, sg * hw, 0.05D);
                ya = yb;
            }
        }
        // кронштейни: тільки на висотах поясів мачти, кінець кожного лежить на заднього поясі (u = -mastHW)
        double[] lv = mastLevels();
        for (int k = 0; k < lv.length; k++) {
            double y = lv[k];
            if (y < y0 + 0.2D || y > y1 - 0.2D) continue;
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, ladU(y), y, sg * hw, -mastHW(y), y, sg * hw, 0.035D);
            }
        }

        // поручні оглядового майданчика (верхній і середній прути й стійки)
        double y = TOP_PLAT_Y, ph = TOP_PLAT_HW, rt = y + 1.10D, rm = y + 0.58D, rs = 0.045D;
        double[][] c = { { ph, ph }, { -ph, ph }, { -ph, -ph }, { ph, -ph } };
        for (int k = 0; k < 4; k++) {
            double[] a = c[k], b = c[(k + 1) & 3];
            LepGeo.beam(t, a[0], rt, a[1], b[0], rt, b[1], rs);
            LepGeo.beam(t, a[0], rm, a[1], b[0], rm, b[1], rs);
            LepGeo.beam(t, a[0], y, a[1], a[0], rt, a[1], rs);
            LepGeo.beam(t, (a[0] + b[0]) * 0.5D, y, (a[1] + b[1]) * 0.5D, (a[0] + b[0]) * 0.5D, rt, (a[1] + b[1]) * 0.5D, rs);
        }
    }

    /** Бічні пульти стоять на фіксованій позиції вздовж u, незалежно від сидіння. */
    private static final double PANEL_U = 0.85D;

    private static void rotPanel(Tessellator t) {
        // приборка по боках від сидіння (спереду нічого немає, щоб було видно): два бічні пульти
        double fl = CAB_FLOOR;
        for (int sw = -1; sw <= 1; sw += 2) {
            double w = CAB_W + sw * 0.70D;
            LepGeo.boxUV(t, PANEL_U, fl + 0.30D, w, 0.34D, 0.30D, 0.20D, UV_CASING, PANEL_ATLAS);
            panelFace(t, PANEL_U, fl + 0.605D, w, 0.30D, 0.14D, sw);
        }
    }

    /**
     * Горизонтальна плита приладів зі ШИРОКОЮ віссю текстури вздовж u (уперед), без розтягування:
     * плита 0,60 x 0,28 повторює пропорції 2:1 текстури. Верх картинки дивиться до сидіння.
     * sw: бік пульта (+1 / -1 по w).
     */
    private static void panelFace(Tessellator t, double cu, double y, double cw, double hu, double hw, int sw) {
        double x1 = cu - hu, x2 = cu + hu, z1 = cw - hw, z2 = cw + hw;
        double u0 = (UV_CLUSTER[0] + 0.05D) / PANEL_ATLAS, v0 = (UV_CLUSTER[1] + 0.05D) / PANEL_ATLAS;
        double u1 = (UV_CLUSTER[2] - 0.05D) / PANEL_ATLAS, v1 = (UV_CLUSTER[3] - 0.05D) / PANEL_ATLAS;
        // внутрішній край (до сидіння): z1 для sw = +1, z2 для sw = -1
        double vIn = v0, vOut = v1;
        double vz1 = sw > 0 ? vIn : vOut, vz2 = sw > 0 ? vOut : vIn;
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(x1, y, z2, u0, vz2);
        t.addVertexWithUV(x2, y, z2, u1, vz2);
        t.addVertexWithUV(x2, y, z1, u1, vz1);
        t.addVertexWithUV(x1, y, z1, u0, vz1);
    }

    private static void glass(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, wt = CAB_WALL_TOP, roof = CAB_ROOF, sill = CAB_SILL;
        double back = cu - hu, front = cu + hu, top = front + CAB_LEAN;
        double mid = (wt + roof) * 0.5D, hh = (roof - wt) * 0.5D;

        // задня й права (+w) стіни: скло над нижніми стінами
        LepGeo.box(t, (WIN_X0 + WIN_X1) * 0.5D, (WIN_Y0 + WIN_Y1) * 0.5D, cw + hw - 0.02D,
                   (WIN_X1 - WIN_X0) * 0.5D, (WIN_Y1 - WIN_Y0) * 0.5D, 0.01D);
        // ліва (-w) стіна: скло по обидва боки від дверей
        double wl = cw - hw + 0.02D;
        double a0 = back + 0.06D, a1 = DOOR_U0 - 0.06D, b0 = DOOR_U1 + 0.06D, b1 = front - 0.06D;
        LepGeo.box(t, (a0 + a1) * 0.5D, mid, wl, (a1 - a0) * 0.5D, hh, 0.01D);
        LepGeo.box(t, (b0 + b1) * 0.5D, mid, wl, (b1 - b0) * 0.5D, hh, 0.01D);
        // віконце в дверях
        double dm = (DOOR_U0 + DOOR_U1) * 0.5D, dh = (DOOR_U1 - DOOR_U0) * 0.5D - 0.12D;
        LepGeo.box(t, dm, fl + 1.45D, cw - hw - 0.058D, dh, 0.30D, 0.006D);

        // переднє скло: похиле, верх уперед (від підвіконня до даху)
        double wA = cw - hw + 0.07D, wB = cw + hw - 0.07D;
        double uLo = front + 0.01D, yLo = sill + 0.03D, uHi = top - 0.01D, yHi = roof - 0.03D;
        slopedQuad(t, uLo, yLo, wA, uLo, yLo, wB, uHi, yHi, wB, uHi, yHi, wA, yHi - yLo, -(uHi - uLo), 0.0D);
        // бічні трикутні шибки по обидва боки похилого скла
        for (int sw = -1; sw <= 1; sw += 2) {
            double w = cw + sw * (hw - 0.02D);
            slopedQuad(t, front + 0.02D, yLo, w, front + 0.02D, yHi, w, uHi - 0.03D, yHi, w, uHi - 0.03D, yHi, w, 0.0D, 0.0D, sw);
        }
    }

    /** Скляна грань з обох боків (n — зовнішня нормаль першого боку). */
    private static void slopedQuad(Tessellator t,
                                   double u1, double y1, double w1, double u2, double y2, double w2,
                                   double u3, double y3, double w3, double u4, double y4, double w4,
                                   double nu, double ny, double nw) {
        double l = Math.sqrt(nu * nu + ny * ny + nw * nw);
        nu /= l; ny /= l; nw /= l;
        t.setNormal((float) nu, (float) ny, (float) nw);
        t.addVertexWithUV(u1, y1, w1, 0, 1); t.addVertexWithUV(u2, y2, w2, 1, 1);
        t.addVertexWithUV(u3, y3, w3, 1, 0); t.addVertexWithUV(u4, y4, w4, 0, 0);
        t.setNormal((float) -nu, (float) -ny, (float) -nw);
        t.addVertexWithUV(u4, y4, w4, 0, 0); t.addVertexWithUV(u3, y3, w3, 1, 0);
        t.addVertexWithUV(u2, y2, w2, 1, 1); t.addVertexWithUV(u1, y1, w1, 0, 1);
    }

    // ------------------------------------------------------------------ платформа лебідки

    /**
     * Платформа лебідки: невеликий настил, що просто висить на кінці контрстріли (продовження її нижніх поясів,
     * без власного каркаса). Барабан, редуктор і двигун стоять ПОПЕРЕК (вісь уздовж w).
     */
    private static final double RAIL_A0 = CJ_LEN + 0.10D;
    private static final double WINCH_A1 = CJ_LEN + 3.30D;
    private static final double PLAT_END = WINCH_A1 + 0.10D;
    private static final double WINCH_DECK = JIB_Y + 0.12D;
    private static final double WINCH_HW = 1.95D;
    private static final double DRUM_A = CJ_LEN + 1.25D;
    private static final double DRUM_Y = WINCH_DECK + 0.70D;
    private static final double DRUM_R = 0.40D, DRUM_RF = 0.62D, DRUM_HW = 0.55D;
    private static final double CTRL_A = CJ_LEN + 2.55D, CTRL_W = 1.20D;
    /** Ролик на верхівці мачти. */
    private static final double ROLL_Y = APEX_Y + 0.55D, ROLL_R = 0.34D;

    /** Ролик (шків) на верхівці мачти з віссю вздовж w. */
    private static void roller(Tessellator t) {
        cylW(t, -0.12D, 0.12D, 0.0D, ROLL_Y, ROLL_R, 14);
        LepGeo.beam(t, 0, ROLL_Y, -0.28D, 0, ROLL_Y, 0.28D, 0.06D);
    }

    /** Настил, редуктор, двигун (поперек) і шафа керування (фарбовані). */
    private static void winchTint(Tessellator t) {
        double d0 = CJ_LEN, d1 = PLAT_END;
        LepGeo.box(t, -(d0 + d1) * 0.5D, WINCH_DECK - 0.05D, 0, (d1 - d0) * 0.5D, 0.06D, WINCH_HW);
        double ow = WINCH_HW - 0.05D, y = JIB_Y;
        // балки настилу: продовжують нижні пояси контрстріли
        LepGeo.beam(t, -CJ_LEN, y, -ow, -CJ_LEN, y, ow, 0.10D);
        LepGeo.beam(t, -PLAT_END, y, -ow, -PLAT_END, y, ow, 0.10D);
        LepGeo.beam(t, -(CJ_LEN + 1.6D), y, -ow, -(CJ_LEN + 1.6D), y, ow, 0.08D);
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, -CJ_LEN, y, sg * ow, -PLAT_END, y, sg * ow, 0.10D);
            LepGeo.beam(t, -CJ_LEN, y, sg * CJ_HW_TIP, -PLAT_END, y, sg * ow, 0.08D);
        }
        // редуктор з одного боку барабана, двигун із другого
        LepGeo.box(t, -DRUM_A, DRUM_Y, 0.92D, 0.45D, 0.45D, 0.30D);
        LepGeo.box(t, -DRUM_A, DRUM_Y - 0.03D, -1.17D, 0.40D, 0.40D, 0.55D);
        LepGeo.box(t, -CTRL_A, WINCH_DECK + 0.58D, CTRL_W, 0.42D, 0.58D, 0.42D);
    }

    /** Барабан поперек, трос на ньому, поручні навколо платформи. */
    private static void winchDark(Tessellator t) {
        cylW(t, -DRUM_HW, DRUM_HW, -DRUM_A, DRUM_Y, DRUM_R, 14);
        cylW(t, -DRUM_HW, -DRUM_HW + 0.10D, -DRUM_A, DRUM_Y, DRUM_RF, 14);
        cylW(t, DRUM_HW - 0.10D, DRUM_HW, -DRUM_A, DRUM_Y, DRUM_RF, 14);
        cylW(t, -DRUM_HW + 0.10D, DRUM_HW - 0.10D, -DRUM_A, DRUM_Y, DRUM_R + 0.13D, 14);
        LepGeo.box(t, -DRUM_A, DRUM_Y, 0.60D, 0.09D, 0.09D, 0.05D);
        LepGeo.box(t, -DRUM_A, DRUM_Y, -0.60D, 0.09D, 0.09D, 0.05D);
        LepGeo.box(t, -DRUM_A, WINCH_DECK + 0.06D, 0, 0.60D, 0.06D, 1.70D);
        for (int k = 0; k < 5; k++) {
            LepGeo.box(t, -DRUM_A, DRUM_Y + 0.41D, -0.78D - k * 0.20D, 0.30D, 0.03D, 0.04D);
        }
        LepGeo.box(t, -(CTRL_A - 0.42D) + 0.015D, WINCH_DECK + 0.62D, CTRL_W, 0.015D, 0.42D, 0.26D);

        // поручні по всьому периметру платформи
        double rt = WINCH_DECK + 1.00D, rm = WINCH_DECK + 0.52D, rs = 0.045D, w = WINCH_HW - 0.03D;
        double a0 = RAIL_A0, a1 = WINCH_A1;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, -a0, rt, sg * w, -a1, rt, sg * w, rs);
            LepGeo.beam(t, -a0, rm, sg * w, -a1, rm, sg * w, rs);
            for (int k = 0; k <= 3; k++) {
                double a = a0 + (a1 - a0) * k / 3.0D;
                LepGeo.beam(t, -a, WINCH_DECK, sg * w, -a, rt, sg * w, rs);
            }
        }
        for (int e = 0; e < 2; e++) {
            double a = e == 0 ? a0 : a1;
            LepGeo.beam(t, -a, rt, -w, -a, rt, w, rs);
            LepGeo.beam(t, -a, rm, -w, -a, rm, w, rs);
            for (int k = 1; k < 6; k++) {
                double ww = -w + 2.0D * w * k / 6.0D;
                LepGeo.beam(t, -a, WINCH_DECK, ww, -a, rt, ww, rs);
            }
        }
    }

    /** Циліндр із віссю вздовж w (від w0 до w1), центр кільця (uc, cy), n граней. */
    private static void cylW(Tessellator t, double w0, double w1, double uc, double cy, double r, int n) {
        double lo = Math.min(w0, w1), hi = Math.max(w0, w1);
        double[] pu = new double[n], py = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 2.0D * Math.PI * i / n;
            pu[i] = uc + r * Math.sin(a);
            py[i] = cy + r * Math.cos(a);
        }
        double len = hi - lo;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double am = 2.0D * Math.PI * (i + 0.5D) / n;
            t.setNormal((float) Math.sin(am), (float) Math.cos(am), 0.0F);
            double v0 = 2.0D * i / n, v1 = 2.0D * (i + 1) / n;
            t.addVertexWithUV(pu[i], py[i], lo, 0, v0);
            t.addVertexWithUV(pu[i], py[i], hi, len, v0);
            t.addVertexWithUV(pu[j], py[j], hi, len, v1);
            t.addVertexWithUV(pu[j], py[j], lo, 0, v1);
        }
        t.setNormal(0, 0, 1);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t.addVertexWithUV(uc, cy, hi, 0.5D, 0.5D);
            t.addVertexWithUV(pu[j], py[j], hi, 0, 1);
            t.addVertexWithUV(pu[i], py[i], hi, 1, 0);
            t.addVertexWithUV(pu[i], py[i], hi, 1, 0);
        }
        t.setNormal(0, 0, -1);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t.addVertexWithUV(uc, cy, lo, 0.5D, 0.5D);
            t.addVertexWithUV(pu[i], py[i], lo, 1, 0);
            t.addVertexWithUV(pu[j], py[j], lo, 0, 1);
            t.addVertexWithUV(pu[j], py[j], lo, 0, 1);
        }
    }

    /** Циліндр із віссю вздовж u (від u0 до u1), центр кільця (cy, cw), n граней. Грані дивляться назовні. */
    private static void cylU(Tessellator t, double u0, double u1, double cy, double cw, double r, int n) {
        double lo = Math.min(u0, u1), hi = Math.max(u0, u1);
        double[] py = new double[n], pw = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 2.0D * Math.PI * i / n;
            py[i] = cy + r * Math.sin(a);
            pw[i] = cw + r * Math.cos(a);
        }
        double len = hi - lo;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double am = 2.0D * Math.PI * (i + 0.5D) / n;
            t.setNormal(0.0F, (float) Math.sin(am), (float) Math.cos(am));
            double v0 = 2.0D * i / n, v1 = 2.0D * (i + 1) / n;
            t.addVertexWithUV(lo, py[i], pw[i], 0, v0);
            t.addVertexWithUV(hi, py[i], pw[i], len, v0);
            t.addVertexWithUV(hi, py[j], pw[j], len, v1);
            t.addVertexWithUV(lo, py[j], pw[j], 0, v1);
        }
        t.setNormal(1, 0, 0);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t.addVertexWithUV(hi, cy, cw, 0.5D, 0.5D);
            t.addVertexWithUV(hi, py[j], pw[j], 0, 1);
            t.addVertexWithUV(hi, py[i], pw[i], 1, 0);
            t.addVertexWithUV(hi, py[i], pw[i], 1, 0);
        }
        t.setNormal(-1, 0, 0);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t.addVertexWithUV(lo, cy, cw, 0.5D, 0.5D);
            t.addVertexWithUV(lo, py[i], pw[i], 1, 0);
            t.addVertexWithUV(lo, py[j], pw[j], 0, 1);
            t.addVertexWithUV(lo, py[j], pw[j], 0, 1);
        }
    }

    /**
     * Візок і трос. rope — довжина троса від виходу з-під візка (CABLE_Y) до його кінця; кінець троса це
     * провушина насадки, а в разі гака верх гака. Гак: точка торкання вантажу на HOOK_TIP_DROP нижче.
     */
    private static void drawTrolleyAndHook(double trol, double rope, boolean showHook) {
        if (!showHook) return;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        hook(t, trol, CABLE_Y - rope);
        t.draw();
    }

    /** Жовтий візок: дві бічні рами по обидва боки стріли, поперечини й блок під стрілою. */
    private static void drawTrolley(double trol) {
        Tessellator t = Tessellator.instance;
        double hw = jibHW(trol);
        double y = JIB_Y - 0.12D;
        t.startDrawingQuads();
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.box(t, trol, y - 0.10D, sg * (hw + 0.20D), 0.65D, 0.34D, 0.05D);
            LepGeo.box(t, trol, y + 0.28D, sg * (hw + 0.10D), 0.65D, 0.04D, 0.16D);
            LepGeo.box(t, trol - 0.40D, y - 0.40D, sg * (hw + 0.12D), 0.12D, 0.12D, 0.10D);
            LepGeo.box(t, trol + 0.40D, y - 0.40D, sg * (hw + 0.12D), 0.12D, 0.12D, 0.10D);
        }
        LepGeo.box(t, trol - 0.55D, y - 0.38D, 0, 0.06D, 0.06D, hw + 0.20D);
        LepGeo.box(t, trol + 0.55D, y - 0.38D, 0, 0.06D, 0.06D, hw + 0.20D);
        LepGeo.box(t, trol, y - 0.30D, 0, 0.30D, 0.14D, 0.30D);
        t.draw();
    }

    /** Тонкий сірий трос лебідки: дві жили від візка до обойми/насадки. */
    private static void drawRope(double trol, double rope) {
        Tessellator t = Tessellator.instance;
        double hookTop = CABLE_Y - rope;
        t.startDrawingQuads();
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, trol, CABLE_Y + 0.05D, sg * 0.10D, trol, hookTop, sg * 0.05D, 0.02D);
        }
        // трос від барабана лебідки до ролика на верхівці мачти
        LepGeo.beam(t, -DRUM_A, DRUM_Y + DRUM_R + 0.13D, 0, -0.12D, ROLL_Y + ROLL_R * 0.95D, 0, 0.035D);
        t.draw();
    }

    /**
     * Гакова обойма: дві щоки з блоком, траверса, хвостовик і однорогий гак із запобіжною засувкою.
     * y0 = верх обойми (кінець троса). Найнижча точка гака на HOOK_TIP_DROP нижче, тобто саме там,
     * де рендерер ставить верх вантажу.
     */
    private static void hook(Tessellator t, double u, double y0) {
        // щоки обойми і блок між ними
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.box(t, u, y0 - 0.22D, sg * 0.17D, 0.22D, 0.22D, 0.035D);
        }
        double r = 0.17D;
        int n = 10;
        double[] py = new double[n], pu = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 2.0D * Math.PI * i / n;
            py[i] = y0 - 0.20D + r * Math.sin(a);
            pu[i] = u + r * Math.cos(a);
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            LepGeo.beam(t, pu[i], py[i], -0.12D, pu[j], py[j], -0.12D, 0.05D);
            LepGeo.beam(t, pu[i], py[i], 0.12D, pu[j], py[j], 0.12D, 0.05D);
        }
        LepGeo.box(t, u, y0 - 0.20D, 0, 0.04D, 0.04D, 0.13D);
        // осі й траверса
        LepGeo.box(t, u, y0 - 0.47D, 0, 0.17D, 0.045D, 0.24D);
        LepGeo.box(t, u, y0 - 0.55D, 0, 0.09D, 0.04D, 0.09D);
        // хвостовик і гайка
        double sx = u - 0.08D;
        LepGeo.beam(t, sx, y0 - 0.58D, 0, sx, y0 - 0.80D, 0, 0.11D);
        // тіло гака: дуга від хвостовика через дно до жала
        double cx = u + 0.12D, cy = y0 - 0.80D, rc = 0.20D;
        double aPrev = Math.PI, prevU = cx + rc * Math.cos(aPrev), prevY = cy + rc * Math.sin(aPrev);
        int seg = 8;
        double aEnd = Math.PI * 2.0D + Math.toRadians(62.0D);
        for (int k = 1; k <= seg; k++) {
            double a = Math.PI + (aEnd - Math.PI) * k / seg;
            double nu = cx + rc * Math.cos(a), ny = cy + rc * Math.sin(a);
            double th = 0.13D - 0.05D * (k > seg - 2 ? (k - (seg - 2)) / 2.0D : 0.0D);
            LepGeo.beam(t, prevU, prevY, 0, nu, ny, 0, th);
            prevU = nu;
            prevY = ny;
        }
        // запобіжна засувка від жала до хвостовика
        LepGeo.beam(t, prevU - 0.02D, prevY - 0.03D, 0, sx + 0.06D, y0 - 0.70D, 0, 0.03D);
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
                if (c == 3 && k == 2) {
                    // прохід до кабіни: у поясі грані +w лишаються тільки кінці
                    LepGeo.beam(t, sx[c] * h, y, sz[c] * h, -0.55D, y, sz[c] * h, 0.07D);
                    LepGeo.beam(t, 0.60D, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
                    continue;
                }
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k < n) {
                double y2 = ys[k + 1];
                double h2 = mastHW(y2);
                for (int c = 0; c < 4; c++) {
                    int d = (c + 1) & 3;
                    if (c == 3 && (k == 1 || k == 2)) continue; // без розкосів у прорізі до дверей
                    if (((k + c) & 1) == 0) {
                        LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h2, y2, sz[d] * h2, 0.06D);
                    } else {
                        LepGeo.beam(t, sx[d] * h, y, sz[d] * h, sx[c] * h2, y2, sz[c] * h2, 0.06D);
                    }
                }
            }
        }
    }

    /** Вузли кріплення стріл до мачти: стріли починаються за гранню мачти й чіпляються до її стійок і поясів. */
    private static void mastLinks(Tessellator t) {
        double h = TOWER_HW;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, h, JIB_Y, sg * h, JIB_U0, JIB_Y, sg * JIB_HW_ROOT, 0.13D);
            LepGeo.beam(t, -h, JIB_Y, sg * h, -CJ_A0, JIB_Y, sg * CJ_HW, 0.13D);
        }
        LepGeo.beam(t, h, JIB_Y + 0.30D, 0, JIB_U0, jibTopY(JIB_U0), 0, 0.14D);
        LepGeo.beam(t, -h, JIB_Y + 0.30D, 0, -CJ_A0, cjTopY(CJ_A0), 0, 0.14D);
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

    /** Контрстріла КБ-674: трикутна ферма (два нижні пояси й один верхній по осі). */
    private static void cjLattice(Tessellator t) {
        final int n = CJ_PANELS;
        final double y0 = JIB_Y, a0 = CJ_A0;
        double[] u = new double[n + 1], hw = new double[n + 1], top = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = a0 + (CJ_LEN - a0) * i / n;
            u[i] = -a;
            hw[i] = cjHW(a);
            top[i] = cjTopY(a);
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