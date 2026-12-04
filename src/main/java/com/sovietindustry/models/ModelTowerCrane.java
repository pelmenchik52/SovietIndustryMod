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

        // оголовок стріли: торцева балка й блок (стріла тут звужена)
        LepGeo.box(t, JIB_LEN + 0.06D, JIB_Y + 0.10D, 0, 0.06D, 0.14D, JIB_HW_TIP + 0.05D);
        LepGeo.box(t, JIB_LEN - 0.20D, JIB_Y + 0.12D, 0, 0.20D, 0.10D, 0.12D);
        // торець контрстріли
        LepGeo.box(t, -CJ_LEN - 0.05D, JIB_Y + 0.10D, 0, 0.05D, 0.14D, CJ_HW_TIP + 0.04D);
        // шапка мачти (блоки розтяжок)
        LepGeo.box(t, 0, APEX_Y + 0.15D, 0, 0.32D, 0.15D, 0.32D);

        // контрстріла: бокові поручні вздовж пласкої частини аж до платформи лебідки
        double rt = CJ_TOP + 0.95D, rm = CJ_TOP + 0.50D, rw = CJ_HW + 0.02D, rs = 0.045D;
        double uEnd = -(WINCH_A0 - 0.35D);
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, -2.0D, rt, sg * rw, uEnd, rt, sg * rw, rs);
            LepGeo.beam(t, -2.0D, rm, sg * rw, uEnd, rm, sg * rw, rs);
            for (int k = 0; k <= 8; k++) {
                double u = -2.0D + (uEnd + 2.0D) * k / 8.0D;
                LepGeo.beam(t, u, CJ_TOP, sg * rw, u, rt, sg * rw, rs);
            }
        }

        winchTint(t);
        stays(t);
    }

    /**
     * Розтяжки: ОДНА передня (довга, до стріли приблизно на 57% довжини) і ДВІ задні до різних вузлів
     * контрстріли.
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

    /** Кабіна (фарбована частина): підлога, стіни, двері, стійки, дах. */
    private static void cabTint(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, wt = CAB_WALL_TOP, roof = CAB_ROOF, sill = CAB_SILL;
        double back = cu - hu, front = cu + hu, bayU = front + CAB_BAY;
        double mid = (fl + wt) * 0.5D, hh = (wt - fl) * 0.5D;

        // підлога кабіни (під еркером підлога скляна)
        LepGeo.box(t, cu, fl - 0.15D, cw, hu, 0.15D, hw);
        // задня стіна й бічні нижні стіни
        LepGeo.box(t, back + 0.04D, mid, cw, 0.04D, hh, hw);
        LepGeo.box(t, cu, mid, cw + hw - 0.04D, hu, hh, 0.04D);
        LepGeo.box(t, cu, mid, cw - hw + 0.04D, hu, hh, 0.04D);
        // еркер: низьке підвіконня спереду й по боках
        double bm = (front + bayU) * 0.5D, bh = CAB_BAY * 0.5D, sm = (fl + sill) * 0.5D, sh = (sill - fl) * 0.5D;
        LepGeo.box(t, bayU - 0.04D, sm, cw, 0.04D, sh, hw);
        LepGeo.box(t, bm, sm, cw + hw - 0.04D, bh, sh, 0.04D);
        LepGeo.box(t, bm, sm, cw - hw + 0.04D, bh, sh, 0.04D);

        // стійки: чотири кути основного об'єму + два кути еркера + середня стійка переднього скла
        double pc = (fl + roof) * 0.5D, ph = (roof - fl) * 0.5D;
        for (int sw = -1; sw <= 1; sw += 2) {
            double w = cw + sw * (hw - 0.05D);
            LepGeo.box(t, back + 0.05D, pc, w, 0.05D, ph, 0.05D);
            LepGeo.box(t, front, pc, w, 0.05D, ph, 0.05D);
            LepGeo.box(t, bayU - 0.05D, pc, w, 0.05D, ph, 0.05D);
        }
        LepGeo.box(t, bayU - 0.03D, (sill + roof) * 0.5D, cw, 0.03D, (roof - sill) * 0.5D, 0.03D);

        // дах з козирком над еркером
        LepGeo.box(t, cu + CAB_BAY * 0.5D, roof + 0.06D, cw, hu + CAB_BAY * 0.5D + 0.12D, 0.06D, hw + 0.12D);

        // двері на стіні, зверненій до мачти: полотно, перемичка над ними
        double wd = cw - hw, du0 = DOOR_U0, du1 = DOOR_U1, dm = (du0 + du1) * 0.5D, dh = (du1 - du0) * 0.5D;
        LepGeo.box(t, dm, fl + DOOR_H * 0.5D, wd - 0.025D, dh, DOOR_H * 0.5D, 0.025D);
        LepGeo.box(t, dm, (fl + DOOR_H + roof) * 0.5D - 0.02D, wd + 0.04D, dh + 0.02D, (roof - fl - DOOR_H) * 0.5D + 0.04D, 0.04D);
    }

    private static void rotGray(Tessellator t) {
        // 1-2 бетонні плити, підвішені під контрстрілою (тримачі й тяги малює rotDark)
        for (int i = 0; i < SLAB_A.length; i++) {
            LepGeo.boxTiled(t, -SLAB_A[i], SLAB_Y, 0, SLAB_HX, SLAB_HY, SLAB_HZ, 2.0D);
        }

        // оглядовий майданчик на верхівці мачти
        double y = TOP_PLAT_Y, ph = TOP_PLAT_HW, ty = y - 0.05D;
        double hu = 0.26D, wLo = -0.10D, wHi = 0.42D;
        LepGeo.box(t,  (ph + hu) * 0.5D, ty, 0, (ph - hu) * 0.5D, 0.05D, ph);
        LepGeo.box(t, -(ph + hu) * 0.5D, ty, 0, (ph - hu) * 0.5D, 0.05D, ph);
        LepGeo.box(t, 0, ty, (wLo - ph) * 0.5D, hu, 0.05D, (wLo + ph) * 0.5D);
        LepGeo.box(t, 0, ty, (wHi + ph) * 0.5D, hu, 0.05D, (ph - wHi) * 0.5D);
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
        LepGeo.box(t, (lu0 + lu1) * 0.5D, CAB_FLOOR - 0.05D, (lw0 + lw1) * 0.5D, (lu1 - lu0) * 0.5D, 0.05D, (lw1 - lw0) * 0.5D);
    }

    private static void rotDark(Tessellator t) {
        cabDark(t);
        ladderAndRails(t);
        winchDark(t);

        // антена з сигнальним ліхтарем над шапкою мачти
        LepGeo.beam(t, 0, APEX_Y + 0.3D, 0, 0, APEX_Y + 1.6D, 0, 0.05D);
        LepGeo.box(t, 0, APEX_Y + 1.7D, 0, 0.1D, 0.1D, 0.1D);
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
        double back = cu - hu, front = cu + hu, bayU = front + CAB_BAY;

        // задня панель і антена-ліхтар на даху
        LepGeo.box(t, back - 0.02D, fl + 0.95D, cw, 0.02D, 0.95D, 0.33D);
        LepGeo.box(t, cu + 0.1D, roof + 0.24D, cw + 0.2D, 0.3D, 0.1D, 0.25D);

        // кронштейни під підлогою: консольні балки від мачти й розкоси
        double ow = cw + hw - 0.1D, fy = fl - 0.32D;
        for (int k = -1; k <= 1; k += 2) {
            double bu = cu + k * 0.70D;
            LepGeo.beam(t, bu, fy, TOWER_HW, bu, fy, ow, 0.12D);
            LepGeo.beam(t, bu, fy - 1.70D, TOWER_HW, bu, fy, ow, 0.09D);
        }
        LepGeo.beam(t, cu - 0.70D, fy, ow, cu + 0.70D, fy, ow, 0.10D);
        // підкоси під еркером
        for (int sw = -1; sw <= 1; sw += 2) {
            double w = cw + sw * (hw - 0.10D);
            LepGeo.beam(t, front - 0.20D, fy - 0.80D, w, bayU - 0.10D, fl - 0.30D, w, 0.08D);
        }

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
    private static double ladderW(double y) {
        return Math.min(LADDER_W, mastHW(y) - 0.13D);
    }

    private static void ladderAndRails(Tessellator t) {
        double y0 = 0.25D, y1 = TOP_PLAT_Y + 1.05D, hw = 0.17D;
        // щаблі
        for (double y = y0 + 0.15D; y < y1; y += 0.34D) {
            double w = ladderW(y);
            LepGeo.beam(t, -hw, y, w, hw, y, w, 0.035D);
        }
        // стійки драбини: ламана, що повторює звуження мачти
        double step = 0.75D;
        for (int sg = -1; sg <= 1; sg += 2) {
            double ya = y0;
            while (ya < y1 - 1.0E-6D) {
                double yb = Math.min(y1, ya + step);
                LepGeo.beam(t, sg * hw, ya, ladderW(ya), sg * hw, yb, ladderW(yb), 0.05D);
                ya = yb;
            }
        }
        // кронштейни до стійок мачти кожні ~2 м
        for (double y = 1.6D; y < y1 - 0.3D; y += 2.0D) {
            double m = mastHW(y);
            double w = ladderW(y);
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, sg * hw, y, w, sg * Math.min(m, 0.30D), y, m, 0.035D);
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

    private static void rotPanel(Tessellator t) {
        double cu = CAB_U, front = CAB_U + CAB_HU, fl = CAB_FLOOR;
        // пульт спереду від сидіння: корпус і похила панель приладів
        LepGeo.boxUV(t, front - 0.25D, fl + 0.40D, CAB_W, 0.22D, 0.40D, 0.62D, UV_CASING, PANEL_ATLAS);
        LepGeo.boxUV(t, front - 0.28D, fl + 0.83D, CAB_W, 0.17D, 0.02D, 0.50D, UV_CLUSTER, PANEL_ATLAS);
    }

    private static void glass(Tessellator t) {
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = CAB_FLOOR, wt = CAB_WALL_TOP, roof = CAB_ROOF, sill = CAB_SILL;
        double back = cu - hu, front = cu + hu, bayU = front + CAB_BAY;
        double mid = (wt + roof) * 0.5D, hh = (roof - wt) * 0.5D;

        // задня й права (+w) стіни: скло над нижніми стінами
        LepGeo.box(t, back + 0.02D, mid, cw, 0.01D, hh, hw - 0.06D);
        LepGeo.box(t, cu, mid, cw + hw - 0.02D, hu - 0.06D, hh, 0.01D);
        // ліва (-w) стіна: скло по обидва боки від дверей
        double wl = cw - hw + 0.02D;
        double a0 = back + 0.06D, a1 = DOOR_U0 - 0.06D, b0 = DOOR_U1 + 0.06D, b1 = front - 0.06D;
        LepGeo.box(t, (a0 + a1) * 0.5D, mid, wl, (a1 - a0) * 0.5D, hh, 0.01D);
        LepGeo.box(t, (b0 + b1) * 0.5D, mid, wl, (b1 - b0) * 0.5D, hh, 0.01D);
        // віконце в дверях
        double dm = (DOOR_U0 + DOOR_U1) * 0.5D, dh = (DOOR_U1 - DOOR_U0) * 0.5D - 0.12D;
        LepGeo.box(t, dm, fl + 1.45D, cw - hw - 0.058D, dh, 0.30D, 0.006D);

        // еркер: переднє скло від підвіконня до даху виносить огляд уперед і вниз
        double gm = (sill + roof) * 0.5D, gh = (roof - sill) * 0.5D;
        LepGeo.box(t, bayU - 0.02D, gm, cw, 0.01D, gh, hw - 0.07D);
        double bm = (front + bayU) * 0.5D, bh = CAB_BAY * 0.5D - 0.06D;
        LepGeo.box(t, bm, gm, cw + hw - 0.02D, bh, gh, 0.01D);
        LepGeo.box(t, bm, gm, cw - hw + 0.02D, bh, gh, 0.01D);
        // скляна підлога еркера, щоб бачити вантаж під кабіною
        LepGeo.box(t, bm, fl - 0.02D, cw, CAB_BAY * 0.5D - 0.04D, 0.01D, hw - 0.06D);
    }

    // ------------------------------------------------------------------ платформа лебідки

    /** Платформа лебідки займає плоску ділянку на кінці контрстріли: від WINCH_A0 до WINCH_A1 за віссю назад. */
    private static final double WINCH_A0 = CJ_LEN - CJ_TAPER_LEN - 5.60D;
    private static final double WINCH_A1 = CJ_LEN - CJ_TAPER_LEN - 0.25D;
    private static final double WINCH_DECK = CJ_TOP + 0.17D;
    private static final double WINCH_HW = CJ_HW + 0.22D;
    /** Вісь барабана лебідки. */
    private static final double DRUM_Y = WINCH_DECK + 0.78D;
    private static final double DRUM_A0 = WINCH_A0 + 0.45D, DRUM_A1 = DRUM_A0 + 1.50D;

    /** Підлога, коробка редуктора, двигун, шафа керування (фарбовані). */
    private static void winchTint(Tessellator t) {
        double len = WINCH_A1 - WINCH_A0, mid = (WINCH_A0 + WINCH_A1) * 0.5D;
        LepGeo.box(t, -mid, WINCH_DECK - 0.05D, 0, len * 0.5D, 0.06D, WINCH_HW);

        // редуктор, двигун і шафа підряд за барабаном
        double g0 = DRUM_A1 + 0.05D, g1 = g0 + 1.00D;
        LepGeo.box(t, -(g0 + g1) * 0.5D, DRUM_Y, 0, (g1 - g0) * 0.5D, 0.52D, 0.50D);
        double m0 = g1 + 0.02D, m1 = m0 + 1.65D;
        LepGeo.box(t, -(m0 + m1) * 0.5D, DRUM_Y - 0.03D, 0, (m1 - m0) * 0.5D, 0.46D, 0.46D);
        double c0 = m1 + 0.20D, c1 = Math.min(WINCH_A1 - 0.10D, c0 + 0.75D);
        LepGeo.box(t, -(c0 + c1) * 0.5D, WINCH_DECK + 0.58D, 0.0D, (c1 - c0) * 0.5D, 0.58D, 0.45D);
    }

    /** Барабан із тросом, поручні платформи, ребра охолодження. */
    private static void winchDark(Tessellator t) {
        double r = 0.46D, rf = 0.70D;
        // сердечник барабана, фланці, намотаний трос
        cylU(t, -DRUM_A1, -DRUM_A0, DRUM_Y, 0.0D, r, 14);
        cylU(t, -(DRUM_A0 + 0.10D), -(DRUM_A0), DRUM_Y, 0.0D, rf, 14);
        cylU(t, -(DRUM_A1), -(DRUM_A1 - 0.10D), DRUM_Y, 0.0D, rf, 14);
        cylU(t, -(DRUM_A1 - 0.10D), -(DRUM_A0 + 0.10D), DRUM_Y, 0.0D, r + 0.13D, 14);
        // вал між барабаном і редуктором, рама під лебідкою
        LepGeo.box(t, -(DRUM_A1 + 0.025D), DRUM_Y, 0, 0.025D, 0.10D, 0.10D);
        LepGeo.box(t, -(WINCH_A0 + WINCH_A1) * 0.5D + 0.4D, WINCH_DECK + 0.06D, 0,
                   (WINCH_A1 - WINCH_A0) * 0.5D - 0.7D, 0.06D, 0.62D);
        // ребра охолодження двигуна
        double m0 = DRUM_A1 + 0.05D + 1.00D + 0.02D;
        for (int k = 0; k < 6; k++) {
            double a = m0 + 0.15D + k * 0.27D;
            LepGeo.box(t, -a, DRUM_Y + 0.47D, 0, 0.04D, 0.03D, 0.34D);
        }
        // двері шафи керування
        double c0 = m0 + 1.65D + 0.20D;
        LepGeo.box(t, -(c0 + 0.37D), WINCH_DECK + 0.62D, 0.46D, 0.28D, 0.45D, 0.015D);

        // поручні платформи: периметр з двома прутами
        double rt = WINCH_DECK + 1.00D, rm = WINCH_DECK + 0.52D, rs = 0.045D, w = WINCH_HW - 0.03D;
        double a0 = WINCH_A0, a1 = WINCH_A1;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, -a0, rt, sg * w, -a1, rt, sg * w, rs);
            LepGeo.beam(t, -a0, rm, sg * w, -a1, rm, sg * w, rs);
            for (int k = 0; k <= 5; k++) {
                double a = a0 + (a1 - a0) * k / 5.0D;
                LepGeo.beam(t, -a, WINCH_DECK, sg * w, -a, rt, sg * w, rs);
            }
        }
        LepGeo.beam(t, -a1, rt, -w, -a1, rt, w, rs);
        LepGeo.beam(t, -a1, rm, -w, -a1, rm, w, rs);
        LepGeo.beam(t, -a1, WINCH_DECK, -w, -a1, rt, -w, rs);
        LepGeo.beam(t, -a1, WINCH_DECK, w, -a1, rt, w, rs);
        // з боку мачти прохід до платформи лишається відкритим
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
            hook(t, trol, hookTop);
        }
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