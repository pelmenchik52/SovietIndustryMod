package com.sovietindustry.models;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * Портовий портальний кран зі стрілою, що опускається (за фото-референсом).
 *
 * Нерухома частина: портал на чотирьох ногах (по дві на кожній рейці), ходові візки, бічні й поперечні ригелі, платформа.
 * Обертова частина на платформі: колона, машинне відділення, кабіна оператора.
 * Стрілова система з чотирма шарнірами (див. PortCraneKin): стріла від низу колони, оттяжка від верху колони,
 * хобот із гаком, хвіст оттяжки з противагою. Геометрія стріли кешується за кутом з кроком 0.5 градуса.
 *
 * Сірі: портал, колона, стріла, оттяжка, хобот. Фарбуються: машинне відділення, кабіна, противага.
 */
@SideOnly(Side.CLIENT)
public class ModelPortCrane {

    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation CABIN = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");

    private static final float GR = 0.60F, GG = 0.62F, GB = 0.66F;

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double PLAT = PortCraneKin.PLAT;

    /** Розміри кабіни оператора в обертовій системі (u уперед, v над платформою, w убік). */
    private static final double CAB_U = 2.6D, CAB_HU = 1.4D, CAB_V0 = 0.45D, CAB_V1 = 2.85D, CAB_HW = 1.25D;

    private final Map<Integer, Integer> portalLists = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> boomLists = new HashMap<Integer, Integer>();
    private int rotBase = -1;

    // ------------------------------------------------------------ вхід

    public void render(int span, double phi, double theta, double hy, float r, float g, float b, boolean cabOpen) {
        Minecraft mc = Minecraft.getMinecraft();
        Integer pid = portalLists.get(Integer.valueOf(span));
        if (pid == null) {
            int base = GLAllocation.generateDisplayLists(2);
            GL11.glNewList(base, GL11.GL_COMPILE);
            buildPortalGray(span);
            GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE);
            buildPortalDark(span);
            GL11.glEndList();
            pid = Integer.valueOf(base);
            portalLists.put(Integer.valueOf(span), pid);
        }
        if (rotBase < 0) {
            rotBase = GLAllocation.generateDisplayLists(3);
            GL11.glNewList(rotBase, GL11.GL_COMPILE);
            buildRotGray();
            GL11.glEndList();
            GL11.glNewList(rotBase + 1, GL11.GL_COMPILE);
            buildRotTint();
            GL11.glEndList();
            GL11.glNewList(rotBase + 2, GL11.GL_COMPILE);
            buildRotDark();
            GL11.glEndList();
        }
        int tk = (int) Math.round(PortCraneKin.clampTheta(theta) * 2.0D);
        Integer bid = boomLists.get(Integer.valueOf(tk));
        if (bid == null) {
            double th = tk / 2.0D;
            int base = GLAllocation.generateDisplayLists(3);
            GL11.glNewList(base, GL11.GL_COMPILE);
            buildBoomGray(th);
            GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE);
            buildBoomTint(th);
            GL11.glEndList();
            GL11.glNewList(base + 2, GL11.GL_COMPILE);
            buildBoomDark(th);
            GL11.glEndList();
            bid = Integer.valueOf(base);
            boomLists.put(Integer.valueOf(tk), bid);
        }
        double[] sol = PortCraneKin.solve(theta);

        // --- сірий метал
        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(pid.intValue());
        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, PLAT, 0.0D);
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glCallList(rotBase);
        GL11.glCallList(bid.intValue());

        // --- фарбовані частини
        GL11.glColor3f(r, g, b);
        GL11.glCallList(rotBase + 1);
        GL11.glCallList(bid.intValue() + 1);
        drawCab(cabOpen, false);

        // --- темні деталі
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(DARK);
        GL11.glCallList(rotBase + 2);
        GL11.glCallList(bid.intValue() + 2);
        drawCab(cabOpen, true);
        drawHook(sol, hy);

        // --- скло
        if (!cabOpen) {
            mc.renderEngine.bindTexture(CABIN);
            drawGlass();
        }
        GL11.glPopMatrix();

        mc.renderEngine.bindTexture(DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(pid.intValue() + 1);
    }

    // ------------------------------------------------------------ геометричні помічники

    /** Усічена піраміда (нога): знизу переріз (cx0, cz0, hx0, hz0) на висоті y0, зверху (cx1, cz1, hx1, hz1) на y1. */
    private static void frustum(Tessellator t, double cx0, double cz0, double hx0, double hz0, double y0,
                                double cx1, double cz1, double hx1, double hz1, double y1) {
        double[][] bot = { { cx0 - hx0, cz0 - hz0 }, { cx0 + hx0, cz0 - hz0 }, { cx0 + hx0, cz0 + hz0 }, { cx0 - hx0, cz0 + hz0 } };
        double[][] top = { { cx1 - hx1, cz1 - hz1 }, { cx1 + hx1, cz1 - hz1 }, { cx1 + hx1, cz1 + hz1 }, { cx1 - hx1, cz1 + hz1 } };
        double[][] nrm = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 } };
        double h = y1 - y0;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            t.setNormal((float) nrm[i][0], 0.0F, (float) nrm[i][1]);
            t.addVertexWithUV(bot[i][0], y0, bot[i][1], 0, h * 0.5D);
            t.addVertexWithUV(bot[j][0], y0, bot[j][1], 1, h * 0.5D);
            t.addVertexWithUV(top[j][0], y1, top[j][1], 1, 0);
            t.addVertexWithUV(top[i][0], y1, top[i][1], 0, 0);
        }
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(top[0][0], y1, top[0][1], 0, 0);
        t.addVertexWithUV(top[3][0], y1, top[3][1], 0, 1);
        t.addVertexWithUV(top[2][0], y1, top[2][1], 1, 1);
        t.addVertexWithUV(top[1][0], y1, top[1][1], 1, 0);
        t.setNormal(0, -1, 0);
        t.addVertexWithUV(bot[0][0], y0, bot[0][1], 0, 0);
        t.addVertexWithUV(bot[1][0], y0, bot[1][1], 1, 0);
        t.addVertexWithUV(bot[2][0], y0, bot[2][1], 1, 1);
        t.addVertexWithUV(bot[3][0], y0, bot[3][1], 0, 1);
    }

    /**
     * Плоска ферма у площині стріли (u, v) на відстані w убік: два пояси на відстані depth один від одного,
     * стійки й розкіс зигзагом через кожні bay блоків. Рідка, без суцільного X-решітчастого заповнення.
     */
    private static void truss(Tessellator t, double u1, double v1, double u2, double v2, double w,
                              double depth, double chordTh, double webTh, double bay) {
        double len = Math.sqrt((u2 - u1) * (u2 - u1) + (v2 - v1) * (v2 - v1));
        if (len < 1.0E-6D) return;
        double du = (u2 - u1) / len, dv = (v2 - v1) / len;
        double nu = -dv, nv = du;
        double h = depth * 0.5D;
        int n = Math.max(2, (int) Math.round(len / bay));
        LepGeo.beam(t, u1 + nu * h, v1 + nv * h, w, u2 + nu * h, v2 + nv * h, w, chordTh);
        LepGeo.beam(t, u1 - nu * h, v1 - nv * h, w, u2 - nu * h, v2 - nv * h, w, chordTh);
        for (int i = 1; i < n; i++) {
            double pu = u1 + (u2 - u1) * i / n;
            double pv = v1 + (v2 - v1) * i / n;
            LepGeo.beam(t, pu + nu * h, pv + nv * h, w, pu - nu * h, pv - nv * h, w, webTh);
        }
        for (int i = 0; i < n; i++) {
            double au = u1 + (u2 - u1) * i / n, av = v1 + (v2 - v1) * i / n;
            double bu = u1 + (u2 - u1) * (i + 1) / n, bv = v1 + (v2 - v1) * (i + 1) / n;
            double sgn = (i & 1) == 0 ? 1.0D : -1.0D;
            LepGeo.beam(t, au - nu * h * sgn, av - nv * h * sgn, w, bu + nu * h * sgn, bv + nv * h * sgn, w, webTh);
        }
    }

    // ------------------------------------------------------------ портал (нерухомий)

    private static void buildPortalGray(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double fx = TileEntityPortCrane.FOOT_X, tx = TileEntityPortCrane.TOP_X;
        double bhx = TileEntityPortCrane.LEG_HALF_X, bhz = TileEntityPortCrane.LEG_HALF_Z;
        double base = RAIL_TOP + 0.55D;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                frustum(t, sx * fx, sz * gauge, bhx, bhz, base, sx * tx, sz * gauge, bhx - 0.2D, bhz - 0.1D, PLAT - 1.0D);
            }
        }
        for (int sz = -1; sz <= 1; sz += 2) {
            // бічний ригель уздовж колії під платформою і зв'язок між ногами на половині висоти
            LepGeo.box(t, 0.0D, PLAT - 1.0D, sz * gauge, tx + 0.8D, 0.6D, 0.55D);
            double midX = fx + (tx - fx) * 0.45D;
            LepGeo.box(t, 0.0D, PLAT * 0.45D, sz * gauge, midX, 0.18D, 0.28D);
            // розкіс: від низу ноги до ригеля
            LepGeo.beam(t, -fx + 0.2D, base + 1.0D, sz * gauge, -tx + 0.4D, PLAT * 0.45D, sz * gauge, 0.2D);
            LepGeo.beam(t, fx - 0.2D, base + 1.0D, sz * gauge, tx - 0.4D, PLAT * 0.45D, sz * gauge, 0.2D);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            LepGeo.box(t, sx * tx, PLAT - 1.0D, 0.0D, 0.8D, 0.6D, gauge);
        }
        LepGeo.box(t, 0.0D, PLAT - 0.2D, 0.0D, tx + 0.8D, 0.2D, gauge + 0.6D);
        t.draw();
    }

    private static void buildPortalDark(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double fx = TileEntityPortCrane.FOOT_X;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double x = sx * fx, z = sz * gauge;
                LepGeo.box(t, x, RAIL_TOP + 0.3D, z, 1.35D, 0.12D, 0.4D);
                LepGeo.box(t, x, RAIL_TOP + 0.38D, z, 1.0D, 0.18D, 0.5D);
                for (int w = -1; w <= 1; w += 2) {
                    LepGeo.box(t, x + w * 0.85D, RAIL_TOP + 0.11D, z, 0.16D, 0.11D, 0.22D);
                    LepGeo.box(t, x - w * 0.3D, RAIL_TOP + 0.11D, z, 0.16D, 0.11D, 0.22D);
                }
            }
        }
        t.draw();
    }

    // ------------------------------------------------------------ обертова частина без стріли (система u, v, w)

    private static void buildRotGray() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // палуба, що крутиться
        LepGeo.box(t, -1.1D, 0.2D, 0.0D, 5.3D, 0.2D, 2.4D);
        // колона: чотири пояси з рідкими в'язями
        double ch = 1.2D;
        double top = PortCraneKin.C0V + 0.6D;
        for (int a = -1; a <= 1; a += 2) {
            for (int c = -1; c <= 1; c += 2) {
                LepGeo.beam(t, a * ch, 0.4D, c * ch, a * ch, top, c * ch, 0.3D);
            }
        }
        int stages = 5;
        double step = (top - 0.4D) / stages;
        for (int i = 0; i <= stages; i++) {
            double y = 0.4D + i * step;
            LepGeo.beam(t, -ch, y, -ch, ch, y, -ch, 0.16D);
            LepGeo.beam(t, -ch, y, ch, ch, y, ch, 0.16D);
            LepGeo.beam(t, -ch, y, -ch, -ch, y, ch, 0.16D);
            LepGeo.beam(t, ch, y, -ch, ch, y, ch, 0.16D);
        }
        for (int i = 0; i < stages; i++) {
            double y0 = 0.4D + i * step, y1 = y0 + step;
            double s = (i & 1) == 0 ? 1.0D : -1.0D;
            LepGeo.beam(t, -ch * s, y0, -ch, ch * s, y1, -ch, 0.12D);
            LepGeo.beam(t, -ch * s, y0, ch, ch * s, y1, ch, 0.12D);
        }
        // головка колони з шарнірами оттяжки і кронштейни шарніра стріли
        LepGeo.box(t, 0.0D, PortCraneKin.C0V, 0.0D, 0.95D, 0.7D, 1.15D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, PortCraneKin.B0U - 0.3D, PortCraneKin.B0V, c * 1.05D, 0.8D, 0.4D, 0.12D);
            LepGeo.beam(t, ch, 1.0D, c * ch, PortCraneKin.B0U - 0.3D, PortCraneKin.B0V - 0.3D, c * 1.05D, 0.2D);
        }
        t.draw();
    }

    private static void buildRotTint() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // машинне відділення позаду колони
        LepGeo.boxTiled(t, -3.85D, 2.2D, 0.0D, 2.55D, 1.8D, 2.2D, 0.5D);
        t.draw();
    }

    private static void buildRotDark() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, PortCraneKin.B0U, PortCraneKin.B0V, c * 1.05D, 0.22D, 0.22D, 0.2D);
            LepGeo.box(t, PortCraneKin.C0U, PortCraneKin.C0V, c * 1.15D, 0.22D, 0.22D, 0.12D);
        }
        // вентиляційна решітка на машинному відділенні
        LepGeo.box(t, -4.2D, 4.1D, 0.0D, 0.8D, 0.1D, 0.8D);
        t.draw();
    }

    // ------------------------------------------------------------ стріла (залежить від кута)

    private static void buildBoomGray(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu = s[PortCraneKin.TU], tv = s[PortCraneKin.TV];

        // стріла: дві ферми з поперечними зв'язками
        for (int c = -1; c <= 1; c += 2) {
            truss(t, PortCraneKin.B0U, PortCraneKin.B0V, j1u, j1v, c * 0.95D, 1.1D, 0.28D, 0.15D, 1.7D);
        }
        for (int i = 1; i < 6; i++) {
            double f = i / 6.0D;
            double pu = PortCraneKin.B0U + (j1u - PortCraneKin.B0U) * f;
            double pv = PortCraneKin.B0V + (j1v - PortCraneKin.B0V) * f;
            LepGeo.beam(t, pu, pv, -0.95D, pu, pv, 0.95D, 0.16D);
        }

        // оттяжка від верху колони до верхнього шарніра хобота
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, PortCraneKin.C0U, PortCraneKin.C0V, c * 0.75D, j2u, j2v, c * 0.75D, 0.34D);
        }
        for (int i = 1; i < 5; i++) {
            double f = i / 5.0D;
            double pu = PortCraneKin.C0U + (j2u - PortCraneKin.C0U) * f;
            double pv = PortCraneKin.C0V + (j2v - PortCraneKin.C0V) * f;
            LepGeo.beam(t, pu, pv, -0.75D, pu, pv, 0.75D, 0.16D);
        }

        // хвіст оттяжки з противагою
        double[] k = PortCraneKin.tailEnd(s);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, PortCraneKin.C0U, PortCraneKin.C0V, c * 0.75D, k[0], k[1], c * 0.75D, 0.4D);
        }

        // хобот: ланка J1-J2 і ферма до кінця
        for (int c = -1; c <= 1; c += 2) {
            double w = c * 0.75D;
            LepGeo.beam(t, j1u, j1v, w, j2u, j2v, w, 0.4D);
            LepGeo.beam(t, j2u, j2v, w, tu, tv, w, 0.34D);
            LepGeo.beam(t, j1u, j1v, w, tu, tv, w, 0.28D);
            for (int i = 1; i < 6; i++) {
                double f = i / 6.0D;
                double au = j2u + (tu - j2u) * f, av = j2v + (tv - j2v) * f;
                double bu = j1u + (tu - j1u) * f, bv = j1v + (tv - j1v) * f;
                LepGeo.beam(t, au, av, w, bu, bv, w, 0.13D);
                if (i < 5) {
                    double cu = j1u + (tu - j1u) * (f + 1.0D / 6.0D), cv = j1v + (tv - j1v) * (f + 1.0D / 6.0D);
                    LepGeo.beam(t, au, av, w, cu, cv, w, 0.11D);
                }
            }
        }
        for (int i = 1; i < 5; i++) {
            double f = i / 5.0D;
            double au = j2u + (tu - j2u) * f, av = j2v + (tv - j2v) * f;
            LepGeo.beam(t, au, av, -0.75D, au, av, 0.75D, 0.14D);
        }
        // верхні шарнірні вузли і голівка хобота
        LepGeo.beam(t, j1u, j1v, -0.75D, j1u, j1v, 0.75D, 0.3D);
        LepGeo.beam(t, j2u, j2v, -0.75D, j2u, j2v, 0.75D, 0.3D);
        LepGeo.box(t, tu, tv, 0.0D, 0.4D, 0.4D, 0.8D);
        t.draw();
    }

    private static void buildBoomTint(double theta) {
        double[] s = PortCraneKin.solve(theta);
        double[] k = PortCraneKin.tailEnd(s);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        LepGeo.boxTiled(t, k[0], k[1] - 0.7D, 0.0D, 1.0D, 0.85D, 1.4D, 0.5D);
        t.draw();
    }

    private static void buildBoomDark(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        LepGeo.box(t, s[PortCraneKin.J1U], s[PortCraneKin.J1V], 0.0D, 0.18D, 0.18D, 0.95D);
        LepGeo.box(t, s[PortCraneKin.J2U], s[PortCraneKin.J2V], 0.0D, 0.18D, 0.18D, 0.95D);
        LepGeo.box(t, s[PortCraneKin.TU], s[PortCraneKin.TV] - 0.3D, 0.0D, 0.22D, 0.22D, 0.55D);
        t.draw();
    }

    // ------------------------------------------------------------ кабіна оператора (малюється щоразу: це кілька коробок)

    /**
     * Кабіна. Якщо гравець сидить усередині й дивиться від першої особи (open), стін і скла немає, лише підлога, дах,
     * стійки й пульт, щоб було видно назовні. Фарбований каркас малюється у проході tint (dark = false), пульт у темному.
     */
    private static void drawCab(boolean open, boolean dark) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double cy = (CAB_V0 + CAB_V1) * 0.5D, hy = (CAB_V1 - CAB_V0) * 0.5D;
        if (!dark) {
            if (open) {
                LepGeo.box(t, CAB_U, CAB_V0 + 0.05D, 0.0D, CAB_HU, 0.05D, CAB_HW);
                LepGeo.box(t, CAB_U, CAB_V1, 0.0D, CAB_HU + 0.05D, 0.07D, CAB_HW + 0.05D);
                for (int a = -1; a <= 1; a += 2) {
                    for (int c = -1; c <= 1; c += 2) {
                        LepGeo.box(t, CAB_U + a * (CAB_HU - 0.05D), cy, c * (CAB_HW - 0.05D), 0.06D, hy, 0.06D);
                    }
                }
                LepGeo.box(t, CAB_U - CAB_HU + 0.05D, cy, 0.0D, 0.05D, hy, CAB_HW);
            } else {
                LepGeo.boxTiled(t, CAB_U, cy, 0.0D, CAB_HU, hy, CAB_HW, 0.5D);
            }
        } else if (open) {
            LepGeo.box(t, CAB_U + CAB_HU - 0.45D, CAB_V0 + 0.4D, 0.0D, 0.3D, 0.35D, 1.0D);
        }
        t.draw();
    }

    private static void drawGlass() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double cy = 1.85D;
        LepGeo.box(t, CAB_U + CAB_HU + 0.02D, cy, 0.0D, 0.02D, 0.65D, 0.95D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, CAB_U + 0.3D, cy, c * (CAB_HW + 0.02D), 1.0D, 0.65D, 0.02D);
        }
        t.draw();
    }

    // ------------------------------------------------------------ гак і трос

    /** Трос від голівки хобота вертикально вниз до гака; hy це висота нижньої точки гака над низом рейкового блока. */
    private static void drawHook(double[] sol, double hy) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double tu = sol[PortCraneKin.TU];
        double tv = sol[PortCraneKin.TV];
        double hookTop = hy + TileEntityPortCrane.HOOK_TIP_DROP - PLAT; // у системі над платформою
        double ropeTop = tv - 0.55D;
        if (hookTop < ropeTop - 0.2D) {
            LepGeo.beam(t, tu - 0.1D, ropeTop, 0.0D, tu - 0.1D, hookTop, 0.0D, 0.07D);
            LepGeo.beam(t, tu + 0.1D, ropeTop, 0.0D, tu + 0.1D, hookTop, 0.0D, 0.07D);
        }
        LepGeo.box(t, tu, hookTop - 0.3D, 0.0D, 0.26D, 0.3D, 0.26D);
        LepGeo.beam(t, tu, hookTop - 0.6D, 0.0D, tu, hookTop - 0.95D, 0.0D, 0.1D);
        LepGeo.box(t, tu, hookTop - 1.0D, 0.0D, 0.16D, 0.05D, 0.16D);
        t.draw();
    }
}
