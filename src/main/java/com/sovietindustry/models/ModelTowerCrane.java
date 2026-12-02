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
 * Модель верхньої частини КБ-674/675/676. Початок координат — центр блока на рівні його низу.
 * Статичні частини компілюються в display lists один раз; візок і гак малюються щокадру.
 * Текстури використовуються ті самі, що й у портового крана.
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

    private static final int L_FIXED_GRAY = 0, L_FIXED_DARK = 1, L_ROT_TINT = 2, L_ROT_GRAY = 3,
                             L_ROT_DARK = 4, L_ROT_PANEL = 5, L_GLASS = 6, L_COUNT = 7;

    private int lists = -1;

    public void render(double phi, double trol, double rope, float r, float g, float b) {
        Minecraft mc = Minecraft.getMinecraft();
        if (lists < 0) build();

        // --- нерухома опора з люком
        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(lists + L_FIXED_GRAY);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_FIXED_DARK);

        // --- обертова частина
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
        drawTrolleyAndHook(mc, trol, rope);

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

    // =========================================================================
    //  НЕРУХОМА ЧАСТИНА
    // =========================================================================

    private static void fixedGray(Tessellator t) {
        double o = HATCH_HW, out = 1.0D;
        double mid = (o + out) * 0.5D, half = (out - o) * 0.5D, cy = BASE_H * 0.5D;
        // квадратна рама навколо отвору люка
        LepGeo.box(t, 0, cy, -mid, out, cy, half);
        LepGeo.box(t, 0, cy,  mid, out, cy, half);
        LepGeo.box(t, -mid, cy, 0, half, cy, o);
        LepGeo.box(t,  mid, cy, 0, half, cy, o);
        // опорно-поворотний круг
        cylinder(t, RING_R, BASE_H, RING_TOP, 16);
    }

    private static void fixedDark(Tessellator t) {
        double o = HATCH_HW - 0.03D;
        // кришка люка (нижня грань блока) + ручка + болти
        LepGeo.box(t, 0, 0.07D, 0, o, 0.03D, o);
        LepGeo.box(t, 0, 0.02D, 0, 0.14D, 0.02D, 0.025D);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.box(t, sx * (o - 0.06D), 0.03D, sz * (o - 0.06D), 0.03D, 0.02D, 0.03D);
            }
        }
        // зубчастий вінець
        cylinder(t, RING_R + 0.07D, 0.80D, 0.92D, 16);
    }

    // =========================================================================
    //  ОБЕРТОВА ЧАСТИНА
    // =========================================================================

    private static void rotTint(Tessellator t) {
        // майданчик
        LepGeo.box(t, 0, 1.15D, 0, 1.6D, 0.15D, 1.2D);
        railing(t);

        // кабіна
        double cu = CAB_U, cw = CAB_W, hu = CAB_HU, hw = CAB_HW;
        double fl = DECK_TOP, wt = CAB_WALL_TOP, roof = CAB_ROOF;
        double mid = (fl + wt) * 0.5D, hh = (wt - fl) * 0.5D;
        LepGeo.box(t, cu, fl - 0.15D, cw, hu, 0.15D, hw);                       // підлога
        LepGeo.box(t, cu + hu - 0.04D, mid, cw, 0.04D, hh, hw);                 // стінки (тонкі: видно зсередини)
        LepGeo.box(t, cu - hu + 0.04D, mid, cw, 0.04D, hh, hw);
        LepGeo.box(t, cu, mid, cw + hw - 0.04D, hu, hh, 0.04D);
        LepGeo.box(t, cu, mid, cw - hw + 0.04D, hu, hh, 0.04D);
        double pc = (fl + roof) * 0.5D, ph = (roof - fl) * 0.5D;
        for (int su = -1; su <= 1; su += 2) {
            for (int sw = -1; sw <= 1; sw += 2) {
                LepGeo.box(t, cu + su * (hu - 0.05D), pc, cw + sw * (hw - 0.05D), 0.05D, ph, 0.05D);
            }
        }
        LepGeo.box(t, cu, roof + 0.06D, cw, hu + 0.12D, 0.06D, hw + 0.12D);     // дах

        // мачта (оголовок), стріла, контрстріла
        mast(t);
        lattice(t, JIB_U0, JIB_LEN, JIB_PANELS, JIB_HW0, JIB_HW1, JIB_H0, JIB_H1, JIB_Y);
        boxLattice(t, -0.5D, -CJ_LEN, CJ_PANELS, CJ_HW, JIB_Y, JIB_Y + CJ_H);

        // кінець стріли й шапка оголовка
        LepGeo.box(t, JIB_LEN + 0.12D, JIB_Y + 0.5D, 0, 0.12D, 0.5D, JIB_HW1 + 0.1D);
        LepGeo.box(t, 0, APEX_Y + 0.15D, 0, 0.3D, 0.15D, 0.3D);

        // лебідка на контрстрілі
        LepGeo.box(t, -3.1D, JIB_Y + CJ_H + 0.65D, 0, 1.3D, 0.65D, 0.62D);

        // розтяжки: передні до стріли, задні до контрстріли
        double th = 0.08D;
        double[] fu = { 11.0D, 23.4D };
        for (int i = 0; i < fu.length; i++) {
            double y = jibTopY(fu[i]);
            LepGeo.beam(t, 0, APEX_Y, 0, fu[i], y, 0, th);
            LepGeo.box(t, fu[i], y + 0.1D, 0, 0.12D, 0.12D, 0.12D);
        }
        double cy = JIB_Y + CJ_H;
        double[] ru = { -CJ_LEN + 0.1D, -6.3D };
        for (int i = 0; i < ru.length; i++) {
            LepGeo.beam(t, 0, APEX_Y, 0, ru[i], cy, 0, th);
            LepGeo.box(t, ru[i], cy + 0.1D, 0, 0.12D, 0.12D, 0.12D);
        }
    }

    private static void rotGray(Tessellator t) {
        // плити противаги
        double cy = JIB_Y + CJ_H;
        double[] us = { -7.5D, -8.8D };
        for (int i = 0; i < us.length; i++) {
            for (int k = 0; k < 2; k++) {
                LepGeo.boxTiled(t, us[i], cy + 0.15D + 0.3D * k, 0, 0.5D, 0.15D, 0.8D, 2.0D);
            }
        }
    }

    private static void rotDark(Tessellator t) {
        // двері кабіни на задній стінці
        LepGeo.box(t, CAB_U - CAB_HU - 0.02D, DECK_TOP + 0.95D, CAB_W, 0.02D, 0.95D, 0.33D);
        // кондиціонер на даху
        LepGeo.box(t, CAB_U + 0.1D, CAB_ROOF + 0.24D, CAB_W + 0.2D, 0.3D, 0.1D, 0.25D);
        // кронштейни під кабіною
        double ow = CAB_W + CAB_HW - 0.1D;
        LepGeo.beam(t, CAB_U - 0.5D, 0.55D, 0.95D, CAB_U - 0.5D, 1.0D, ow, 0.09D);
        LepGeo.beam(t, CAB_U + 0.5D, 0.55D, 0.95D, CAB_U + 0.5D, 1.0D, ow, 0.09D);
        // сидіння оператора
        LepGeo.box(t, SEAT_U, DECK_TOP + 0.12D, SEAT_W, 0.06D, 0.12D, 0.06D);
        LepGeo.box(t, SEAT_U, DECK_TOP + 0.40D, SEAT_W, 0.25D, 0.05D, 0.25D);
        LepGeo.box(t, SEAT_U - 0.22D, DECK_TOP + 0.80D, SEAT_W, 0.04D, 0.30D, 0.24D);
        // джойстики
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, 0.45D, DECK_TOP + 0.60D, SEAT_W + s * 0.55D, 0.45D, DECK_TOP + 0.95D, SEAT_W + s * 0.55D, 0.05D);
            LepGeo.box(t, 0.45D, DECK_TOP + 1.0D, SEAT_W + s * 0.55D, 0.05D, 0.05D, 0.05D);
        }
        // антена й сигнальний вогонь на оголовку
        LepGeo.beam(t, 0, APEX_Y + 0.3D, 0, 0, APEX_Y + 1.8D, 0, 0.05D);
        LepGeo.box(t, 0, APEX_Y + 1.9D, 0, 0.1D, 0.1D, 0.1D);
        // блоки на кінці стріли
        LepGeo.box(t, JIB_LEN + 0.3D, JIB_Y + 0.35D, 0, 0.1D, 0.25D, 0.3D);
        // барабан лебідки (візуально)
        LepGeo.box(t, -3.1D, JIB_Y + CJ_H + 0.4D, 0.7D, 0.5D, 0.3D, 0.08D);
    }

    private static void rotPanel(Tessellator t) {
        LepGeo.boxUV(t, CAB_U + 0.55D, DECK_TOP + 0.4D, CAB_W, 0.22D, 0.4D, 0.62D, UV_CASING, PANEL_ATLAS);
        LepGeo.boxUV(t, CAB_U + 0.52D, DECK_TOP + 0.83D, CAB_W, 0.17D, 0.02D, 0.5D, UV_CLUSTER, PANEL_ATLAS);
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

    // =========================================================================
    //  ВІЗОК І ГАК (динамічно)
    // =========================================================================

    private static void drawTrolleyAndHook(Minecraft mc, double trol, double rope) {
        Tessellator t = Tessellator.instance;
        double hw = jibHW(trol);
        double y = JIB_Y - 0.12D;
        double ry = y - 0.4D;
        double hookY = ry - rope;

        t.startDrawingQuads();
        LepGeo.box(t, trol, y, 0, 0.6D, 0.16D, hw + 0.22D);       // рама візка
        LepGeo.box(t, trol, y - 0.3D, 0, 0.18D, 0.14D, 0.18D);    // блок візка
        LepGeo.beam(t, trol, ry, -0.12D, trol, hookY + 0.5D, -0.12D, 0.04D);
        LepGeo.beam(t, trol, ry, 0.12D, trol, hookY + 0.5D, 0.12D, 0.04D);
        LepGeo.box(t, trol, hookY + 0.35D, 0, 0.28D, 0.18D, 0.2D); // обойма
        t.draw();

        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(0.95F, 0.78F, 0.10F);
        t.startDrawingQuads();
        LepGeo.box(t, trol, hookY + 0.05D, 0, 0.06D, 0.2D, 0.06D);
        LepGeo.box(t, trol, hookY - 0.2D, 0, 0.16D, 0.06D, 0.06D);
        LepGeo.box(t, trol + 0.16D, hookY - 0.1D, 0, 0.05D, 0.12D, 0.06D);
        t.draw();
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
    }

    // =========================================================================
    //  ФЕРМИ
    // =========================================================================

    private static double mastHW(double y) {
        double f = (y - DECK_TOP) / (APEX_Y - DECK_TOP);
        return TOWER_HW + (0.16D - TOWER_HW) * f;
    }

    private static void mast(Tessellator t) {
        int n = 9;
        double[] sx = { 1, 1, -1, -1 }, sz = { 1, -1, -1, 1 };
        double h0 = mastHW(DECK_TOP), h1 = mastHW(APEX_Y);
        for (int c = 0; c < 4; c++) {
            LepGeo.beam(t, sx[c] * h0, DECK_TOP, sz[c] * h0, sx[c] * h1, APEX_Y, sz[c] * h1, 0.13D);
        }
        for (int k = 0; k <= n; k++) {
            double y = DECK_TOP + (APEX_Y - DECK_TOP) * k / n;
            double h = mastHW(y);
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k < n) {
                double y2 = DECK_TOP + (APEX_Y - DECK_TOP) * (k + 1) / n;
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

    /** Трикутна ферма (стріла): два нижніх пояси + верхній, ua..ub може бути й у від'ємний бік. */
    private static void lattice(Tessellator t, double ua, double ub, int n,
                                double hw0, double hw1, double h0, double h1, double y0) {
        double[] u = new double[n + 1], hw = new double[n + 1], top = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double s = (double) i / n;
            u[i] = ua + (ub - ua) * s;
            hw[i] = hw0 + (hw1 - hw0) * s;
            top[i] = y0 + h0 + (h1 - h0) * s;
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
            // діагональ у нижній площині
            double sg2 = (i % 2 == 0) ? 1.0D : -1.0D;
            LepGeo.beam(t, u[i], y0, -sg2 * hw[i], u[i + 1], y0, sg2 * hw[i + 1], 0.05D);
        }
        for (int i = 0; i <= n; i++) {
            LepGeo.beam(t, u[i], y0, -hw[i], u[i], y0, hw[i], 0.07D);
            LepGeo.beam(t, u[i], top[i], 0, u[i], y0, -hw[i], 0.06D);
            LepGeo.beam(t, u[i], top[i], 0, u[i], y0, hw[i], 0.06D);
        }
    }

    /** Коробчаста ферма (контрстріла). */
    private static void boxLattice(Tessellator t, double ua, double ub, int n,
                                   double hw, double y0, double y1) {
        for (int i = 0; i <= n; i++) {
            double u = ua + (ub - ua) * i / n;
            LepGeo.beam(t, u, y0, -hw, u, y0, hw, 0.07D);
            LepGeo.beam(t, u, y1, -hw, u, y1, hw, 0.07D);
            LepGeo.beam(t, u, y0, -hw, u, y1, -hw, 0.07D);
            LepGeo.beam(t, u, y0, hw, u, y1, hw, 0.07D);
            if (i < n) {
                double u2 = ua + (ub - ua) * (i + 1) / n;
                for (int sg = -1; sg <= 1; sg += 2) {
                    LepGeo.beam(t, u, y0, sg * hw, u2, y0, sg * hw, 0.13D);
                    LepGeo.beam(t, u, y1, sg * hw, u2, y1, sg * hw, 0.13D);
                    if ((i & 1) == 0) {
                        LepGeo.beam(t, u, y0, sg * hw, u2, y1, sg * hw, 0.06D);
                    } else {
                        LepGeo.beam(t, u, y1, sg * hw, u2, y0, sg * hw, 0.06D);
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
        LepGeo.beam(t, -hu, top, hw, CAB_U - CAB_HU, top, hw, th);
        LepGeo.beam(t, CAB_U + CAB_HU, top, hw, hu, top, hw, th);
        double[][] posts = {
            { hu, -hw }, { hu, 0 }, { hu, hw }, { -hu, -hw }, { -hu, 0 }, { -hu, hw },
            { 0, -hw }, { -hu * 0.5D, hw } };
        for (int i = 0; i < posts.length; i++) {
            LepGeo.beam(t, posts[i][0], DECK_TOP, posts[i][1], posts[i][0], top, posts[i][1], th);
        }
    }

    // =========================================================================
    //  ПРИМІТИВ
    // =========================================================================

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
