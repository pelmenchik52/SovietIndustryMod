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
 * Повна модель портового портального крана TAKRAF / VEB Kranbau Eberswalde («Кондор»).
 * Побудована за заводським кресленням (поз. 1–19): прозорий А-подібний портал з внутрішньою
 * поворотною трубою-колоною, машинне відділення, винесена кабіна, ярусна башта зі страхувальними
 * півкільцями драбини, шарнірно-зчленована стріла, хобот і коромисло з барабанною противагою.
 */
@SideOnly(Side.CLIENT)
public class ModelPortCrane {

    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation CABIN = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");

    /** Базовий сіро-сталевий колір порталу та несучих рам. */
    private static final float GR = 0.56F, GG = 0.61F, GB = 0.65F;

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double PLAT = PortCraneKin.PLAT;

    /** Габарити кабіни оператора у системі обертової частини (u, v, w). */
    private static final double CAB_U0 = 1.45D, CAB_U1 = 3.95D;
    private static final double CAB_V0 = TileEntityPortCrane.CAB_FLOOR_V;
    private static final double CAB_V1 = CAB_V0 + 2.45D;
    private static final double CAB_CW = TileEntityPortCrane.SEAT_W;
    private static final double CAB_HW = 0.85D;

    private final Map<Integer, Integer> portalLists = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> boomLists = new HashMap<Integer, Integer>();
    private int rotBase = -1;

    // ------------------------------------------------------------ головний вхід рендера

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
            int base = GLAllocation.generateDisplayLists(2);
            GL11.glNewList(base, GL11.GL_COMPILE);
            buildBoomTint(th);
            GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE);
            buildBoomDark(th);
            GL11.glEndList();
            bid = Integer.valueOf(base);
            boomLists.put(Integer.valueOf(tk), bid);
        }
        double[] sol = PortCraneKin.solve(theta);

        // 1. Портал та опорна рама поворотної платформи (сірий метал)
        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(pid.intValue());

        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, PLAT, 0.0D);
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glCallList(rotBase);

        // 2. Фарбовані конструкції крана (колона, машинне відділення, кабіна, стріла, хобот, коромисло)
        GL11.glColor3f(r, g, b);
        GL11.glCallList(rotBase + 1);
        GL11.glCallList(bid.intValue());
        drawCab(cabOpen, false);

        // 3. Темні металеві вузли, сходи, перила, огородження драбин, поліспаст та гак
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(DARK);
        GL11.glCallList(rotBase + 2);
        GL11.glCallList(bid.intValue() + 1);
        drawCab(cabOpen, true);
        drawRopesAndHook(sol, hy);

        // 4. Засклення кабіни оператора
        if (!cabOpen) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(0.82F, 0.94F, 1.0F, 0.44F);
            mc.renderEngine.bindTexture(CABIN);
            drawGlass();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glDisable(GL11.GL_BLEND);
        }
        GL11.glPopMatrix();

        // 5. Темні вузли порталу (візки, колеса, зовнішні сходи, галереї порталу, підп'ятник)
        mc.renderEngine.bindTexture(DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(pid.intValue() + 1);
    }

    // ------------------------------------------------------------ базові будівельні примітиви

    /** Усічена чотиригранна піраміда (коробчата нога порталу). */
    private static void frustum(Tessellator t, double cx0, double cz0, double hx0, double hz0, double y0,
                                double cx1, double cz1, double hx1, double hz1, double y1) {
        double[][] bot = { { cx0 - hx0, cz0 - hz0 }, { cx0 + hx0, cz0 - hz0 }, { cx0 + hx0, cz0 + hz0 }, { cx0 - hx0, cz0 + hz0 } };
        double[][] top = { { cx1 - hx1, cz1 - hz1 }, { cx1 + hx1, cz1 - hz1 }, { cx1 + hx1, cz1 + hz1 }, { cx1 - hx1, cz1 + hz1 } };
        double[][] nrm = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 } };
        double h = Math.abs(y1 - y0);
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

    /** Конічний або циліндричний багатогранник уздовж осі Y. */
    private static void octPrismY(Tessellator t, double cx0, double cz0, double r0, double y0,
                                  double cx1, double cz1, double r1, double y1) {
        int sides = 16;
        double h = Math.abs(y1 - y0);
        for (int i = 0; i < sides; i++) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double nx = Math.cos((a0 + a1) * 0.5D);
            double nz = Math.sin((a0 + a1) * 0.5D);
            t.setNormal((float) nx, 0.0F, (float) nz);
            t.addVertexWithUV(cx0 + c0 * r0, y0, cz0 + s0 * r0, (double) i / sides * 2.0D, h * 0.5D);
            t.addVertexWithUV(cx0 + c1 * r0, y0, cz0 + s1 * r0, (double) (i + 1) / sides * 2.0D, h * 0.5D);
            t.addVertexWithUV(cx1 + c1 * r1, y1, cz1 + s1 * r1, (double) (i + 1) / sides * 2.0D, 0.0D);
            t.addVertexWithUV(cx1 + c0 * r1, y1, cz1 + s0 * r1, (double) i / sides * 2.0D, 0.0D);
        }
        t.setNormal(0, 1, 0);
        for (int i = 0; i < sides; i += 2) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double a2 = 2.0D * Math.PI * (i + 2) / sides;
            t.addVertexWithUV(cx1, y1, cz1, 0.5, 0.5);
            t.addVertexWithUV(cx1 + Math.cos(a0) * r1, y1, cz1 + Math.sin(a0) * r1, 0.5, 1);
            t.addVertexWithUV(cx1 + Math.cos(a1) * r1, y1, cz1 + Math.sin(a1) * r1, 0.8, 0.9);
            t.addVertexWithUV(cx1 + Math.cos(a2) * r1, y1, cz1 + Math.sin(a2) * r1, 1, 0.5);
        }
        t.setNormal(0, -1, 0);
        for (int i = 0; i < sides; i += 2) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double a2 = 2.0D * Math.PI * (i + 2) / sides;
            t.addVertexWithUV(cx0, y0, cz0, 0.5, 0.5);
            t.addVertexWithUV(cx0 + Math.cos(a2) * r0, y0, cz0 + Math.sin(a2) * r0, 1, 0.5);
            t.addVertexWithUV(cx0 + Math.cos(a1) * r0, y0, cz0 + Math.sin(a1) * r0, 0.8, 0.9);
            t.addVertexWithUV(cx0 + Math.cos(a0) * r0, y0, cz0 + Math.sin(a0) * r0, 0.5, 1);
        }
    }

    /** Порожнисте кільце вздовж осі Y (для опорного пояса поворотного круга). */
    private static void ringY(Tessellator t, double rOut, double rIn, double y0, double y1) {
        int sides = 24;
        double h = Math.abs(y1 - y0);
        for (int i = 0; i < sides; i++) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double nx = Math.cos((a0 + a1) * 0.5D);
            double nz = Math.sin((a0 + a1) * 0.5D);
            t.setNormal((float) nx, 0.0F, (float) nz);
            t.addVertexWithUV(c0 * rOut, y0, s0 * rOut, (double) i / sides * 3.0D, h * 0.5D);
            t.addVertexWithUV(c1 * rOut, y0, s1 * rOut, (double) (i + 1) / sides * 3.0D, h * 0.5D);
            t.addVertexWithUV(c1 * rOut, y1, s1 * rOut, (double) (i + 1) / sides * 3.0D, 0.0D);
            t.addVertexWithUV(c0 * rOut, y1, s0 * rOut, (double) i / sides * 3.0D, 0.0D);

            t.setNormal((float) -nx, 0.0F, (float) -nz);
            t.addVertexWithUV(c1 * rIn, y0, s1 * rIn, (double) (i + 1) / sides * 3.0D, h * 0.5D);
            t.addVertexWithUV(c0 * rIn, y0, s0 * rIn, (double) i / sides * 3.0D, h * 0.5D);
            t.addVertexWithUV(c0 * rIn, y1, s0 * rIn, (double) i / sides * 3.0D, 0.0D);
            t.addVertexWithUV(c1 * rIn, y1, s1 * rIn, (double) (i + 1) / sides * 3.0D, 0.0D);

            t.setNormal(0, 1, 0);
            t.addVertexWithUV(c0 * rOut, y1, s0 * rOut, 0, 0);
            t.addVertexWithUV(c1 * rOut, y1, s1 * rOut, 1, 0);
            t.addVertexWithUV(c1 * rIn, y1, s1 * rIn, 1, 1);
            t.addVertexWithUV(c0 * rIn, y1, s0 * rIn, 0, 1);

            t.setNormal(0, -1, 0);
            t.addVertexWithUV(c0 * rIn, y0, s0 * rIn, 0, 0);
            t.addVertexWithUV(c1 * rIn, y0, s1 * rIn, 1, 0);
            t.addVertexWithUV(c1 * rOut, y0, s1 * rOut, 1, 1);
            t.addVertexWithUV(c0 * rOut, y0, s0 * rOut, 0, 1);
        }
    }

    /** Горизонтальний циліндр уздовж осі W (барабани, колеса, осі шарнірів). */
    private static void cylinderW(Tessellator t, double cu, double cv, double w0, double w1, double radius, int sides) {
        for (int i = 0; i < sides; i++) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double nu = Math.cos((a0 + a1) * 0.5D);
            double nv = Math.sin((a0 + a1) * 0.5D);
            t.setNormal((float) nu, (float) nv, 0.0F);
            t.addVertexWithUV(cu + c0 * radius, cv + s0 * radius, w0, 0, 0);
            t.addVertexWithUV(cu + c1 * radius, cv + s1 * radius, w0, 1, 0);
            t.addVertexWithUV(cu + c1 * radius, cv + s1 * radius, w1, 1, 1);
            t.addVertexWithUV(cu + c0 * radius, cv + s0 * radius, w1, 0, 1);
        }
        for (int s = 0; s < 2; s++) {
            double w = s == 0 ? w0 : w1;
            t.setNormal(0, 0, s == 0 ? -1 : 1);
            for (int i = 0; i < sides; i += 2) {
                double a0 = 2.0D * Math.PI * i / sides;
                double a1 = 2.0D * Math.PI * (i + 1) / sides;
                double a2 = 2.0D * Math.PI * (i + 2) / sides;
                if (s == 0) {
                    t.addVertexWithUV(cu, cv, w, 0.5, 0.5);
                    t.addVertexWithUV(cu + Math.cos(a2) * radius, cv + Math.sin(a2) * radius, w, 1, 0.5);
                    t.addVertexWithUV(cu + Math.cos(a1) * radius, cv + Math.sin(a1) * radius, w, 0.8, 0.9);
                    t.addVertexWithUV(cu + Math.cos(a0) * radius, cv + Math.sin(a0) * radius, w, 0.5, 1);
                } else {
                    t.addVertexWithUV(cu, cv, w, 0.5, 0.5);
                    t.addVertexWithUV(cu + Math.cos(a0) * radius, cv + Math.sin(a0) * radius, w, 0.5, 1);
                    t.addVertexWithUV(cu + Math.cos(a1) * radius, cv + Math.sin(a1) * radius, w, 0.8, 0.9);
                    t.addVertexWithUV(cu + Math.cos(a2) * radius, cv + Math.sin(a2) * radius, w, 1, 0.5);
                }
            }
        }
    }

    /** Прямолінійна секція перил: верхній і середній поручні та проміжні стійки. */
    private static void railing(Tessellator t, double x1, double y1, double z1,
                                double x2, double y2, double z2, double height, int posts) {
        LepGeo.beam(t, x1, y1 + height, z1, x2, y2 + height, z2, 0.052D);
        LepGeo.beam(t, x1, y1 + height * 0.52D, z1, x2, y2 + height * 0.52D, z2, 0.038D);
        int n = Math.max(1, posts);
        for (int i = 0; i <= n; i++) {
            double f = (double) i / n;
            double px = x1 + (x2 - x1) * f;
            double py = y1 + (y2 - y1) * f;
            double pz = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, px, py + height, pz, 0.048D);
        }
    }

    /** Страхувальне півкільце безпеки навколо вертикальної драбини. */
    private static void ladderSafetyHoop(Tessellator t, double uCenter, double v, double wBack, double radiusW) {
        int segs = 10;
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * i / segs;
            double a1 = Math.PI * (i + 1) / segs;
            double u0 = uCenter - Math.cos(a0) * 0.42D;
            double w0 = wBack - Math.sin(a0) * radiusW;
            double u1 = uCenter - Math.cos(a1) * 0.42D;
            double w1 = wBack - Math.sin(a1) * radiusW;
            LepGeo.beam(t, u0, v, w0, u1, v, w1, 0.028D);
        }
    }

    /** Коромисло-відтяжка зі сходами та поперечинами. */
    private static void walkwayBeam(Tessellator t, double u1, double v1, double u2, double v2, double halfW, double depth) {
        double len = Math.sqrt((u2 - u1) * (u2 - u1) + (v2 - v1) * (v2 - v1));
        if (len < 1.0E-6D) return;
        double du = (u2 - u1) / len, dv = (v2 - v1) / len;
        double nu = -dv, nv = du;

        for (int c = -1; c <= 1; c += 2) {
            seamlessTaperBeam(t, u1, v1, u2, v2, c * halfW, 0.24D, depth, depth * 0.92D, depth * 0.78D);
        }
        int bays = Math.max(4, (int) Math.round(len / 1.4D));
        for (int i = 1; i < bays; i++) {
            double f = (double) i / bays;
            double pu = u1 + (u2 - u1) * f;
            double pv = v1 + (v2 - v1) * f;
            LepGeo.beam(t, pu, pv, -halfW, pu, pv, halfW, 0.16D);
        }
        int rungs = Math.max(8, (int) Math.round(len / 0.55D));
        double topOff = depth * 0.52D;
        for (int i = 1; i < rungs; i++) {
            double f = (double) i / rungs;
            double pu = u1 + (u2 - u1) * f + nu * topOff;
            double pv = v1 + (v2 - v1) * f + nv * topOff;
            LepGeo.beam(t, pu, pv, -halfW * 0.85D, pu, pv, halfW * 0.85D, 0.04D);
        }
    }

    /** Безшовна балка зі змінним перерізом уздовж прольоту. */
    private static void seamlessTaperBeam(Tessellator t, double u1, double v1, double u2, double v2, double w,
                                          double widthW, double th1, double thMid, double th2) {
        double len = Math.sqrt((u2 - u1) * (u2 - u1) + (v2 - v1) * (v2 - v1));
        if (len < 1.0E-6D) return;
        double du = (u2 - u1) / len, dv = (v2 - v1) / len;
        double nu = -dv, nv = du;

        double[] frac = { 0.0D, 0.35D, 1.0D };
        double[] halfH = { th1 * 0.5D, thMid * 0.5D, th2 * 0.5D };
        double hw = widthW * 0.5D;

        for (int seg = 0; seg < 2; seg++) {
            double f0 = frac[seg], f1 = frac[seg + 1];
            double h0 = halfH[seg], h1 = halfH[seg + 1];
            double au = u1 + (u2 - u1) * f0, av = v1 + (v2 - v1) * f0;
            double bu = u1 + (u2 - u1) * f1, bv = v1 + (v2 - v1) * f1;

            double aTopU = au + nu * h0, aTopV = av + nv * h0;
            double aBotU = au - nu * h0, aBotV = av - nv * h0;
            double bTopU = bu + nu * h1, bTopV = bv + nv * h1;
            double bBotU = bu - nu * h1, bBotV = bv - nv * h1;

            double uvLen = len * (f1 - f0) * 0.5D;

            t.setNormal((float) nu, (float) nv, 0.0F);
            t.addVertexWithUV(aTopU, aTopV, w - hw, 0, 0);
            t.addVertexWithUV(bTopU, bTopV, w - hw, uvLen, 0);
            t.addVertexWithUV(bTopU, bTopV, w + hw, uvLen, 1);
            t.addVertexWithUV(aTopU, aTopV, w + hw, 0, 1);

            t.setNormal((float) -nu, (float) -nv, 0.0F);
            t.addVertexWithUV(aBotU, aBotV, w + hw, 0, 0);
            t.addVertexWithUV(bBotU, bBotV, w + hw, uvLen, 0);
            t.addVertexWithUV(bBotU, bBotV, w - hw, uvLen, 1);
            t.addVertexWithUV(aBotU, aBotV, w - hw, 0, 1);

            t.setNormal(0.0F, 0.0F, -1.0F);
            t.addVertexWithUV(aBotU, aBotV, w - hw, 0, 1);
            t.addVertexWithUV(bBotU, bBotV, w - hw, uvLen, 1);
            t.addVertexWithUV(bTopU, bTopV, w - hw, uvLen, 0);
            t.addVertexWithUV(aTopU, aTopV, w - hw, 0, 0);

            t.setNormal(0.0F, 0.0F, 1.0F);
            t.addVertexWithUV(aTopU, aTopV, w + hw, 0, 0);
            t.addVertexWithUV(bTopU, bTopV, w + hw, uvLen, 0);
            t.addVertexWithUV(bBotU, bBotV, w + hw, uvLen, 1);
            t.addVertexWithUV(aBotU, aBotV, w + hw, 0, 1);
        }
    }

    // ------------------------------------------------------------ ПОРТАЛ ТА ОСНОВНА СТІЙКА БАШТИ (поз. 17)

    private static void buildPortalGray(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double hx = TileEntityPortCrane.LEG_HALF_X, hz = TileEntityPortCrane.LEG_HALF_Z;
        double y0 = TileEntityPortCrane.LEG_BASE_Y, yk = TileEntityPortCrane.KNEE_Y, yt = TileEntityPortCrane.LEG_TOP_Y;
        double tz = TileEntityPortCrane.topZ(gauge);
        double kz = gauge + TileEntityPortCrane.KNEE_OUT;
        double xk = TileEntityPortCrane.legX(yk);
        double xt = TileEntityPortCrane.legX(yt);

        double botHx = hx * 0.84D;
        double botHz = hz * 0.88D;
        double kneeHx = hx * 0.82D;
        double kneeHz = hz * 0.94D;
        double topHx = hx * 0.64D;
        double topHz = hz * 0.74D;

        // 1. Чотири нахилені ноги порталу (нижня частина + плече до верхньої рами)
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double bx = sx * TileEntityPortCrane.legX(y0);
                double bz = sz * TileEntityPortCrane.legZ(y0, gauge);
                LepGeo.boxTiled(t, bx, y0 + 0.14D, bz, botHx + 0.14D, 0.16D, botHz + 0.14D, 0.5D);
                frustum(t, bx, bz, botHx, botHz, y0 + 0.25D,
                    sx * xk, sz * kz, kneeHx, kneeHz, yk);
                frustum(t, sx * xk, sz * kz, kneeHx, kneeHz, yk,
                    sx * xt, sz * tz, topHx, topHz, yt);
            }
            // Поперечні ригелі порталу
            LepGeo.boxTiled(t, sx * xk, yk - 0.12D, 0.0D, kneeHx - 0.08D, 0.60D, kz - kneeHz * 0.25D, 0.5D);
            LepGeo.boxTiled(t, sx * xt, yt + 0.06D, 0.0D, topHx - 0.08D, 0.44D, tz - topHz * 0.20D, 0.5D);
        }

        // 2. Поздовжні балки порталу вздовж колії + підкоси на рівні коліна
        for (int sz = -1; sz <= 1; sz += 2) {
            double zBeam = sz * (kz - 0.10D);
            double zBot = sz * gauge;
            double bx0 = TileEntityPortCrane.legX(y0);
            LepGeo.boxTiled(t, 0.0D, y0 + 0.55D, zBot, bx0, 0.26D, botHz * 0.60D, 0.5D);
            LepGeo.boxTiled(t, 0.0D, yk - 0.12D, zBeam, xk, 0.56D, kneeHz * 0.70D, 0.5D);
            LepGeo.beam(t, 0.0D, y0 + 0.65D, zBot, -xk * 0.70D, yk - 0.35D, zBeam, 0.34D);
            LepGeo.beam(t, 0.0D, y0 + 0.65D, zBot, xk * 0.70D, yk - 0.35D, zBeam, 0.34D);
            LepGeo.boxTiled(t, 0.0D, yt + 0.06D, sz * (tz - 0.06D), xt, 0.42D, topHz * 0.62D, 0.5D);
        }

        // 3. Нижня хрестовина упорного підп'ятника та прямокутна обслуговуюча площадка на рівні yk
        LepGeo.boxTiled(t, 0.0D, yk - 0.12D, 0.0D, xk + 0.12D, 0.56D, 1.55D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, yk - 0.12D, 0.0D, 1.55D, 0.56D, kz - kneeHz * 0.25D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, yk + 0.26D, 0.0D, 2.35D, 0.12D, 2.35D, 0.5D);

        // 4. ПРОЗОРА А-ПОДІБНА ВЕРХНЯ ЧАСТИНА ПОРТАЛУ + ОПОРНЕ КІЛЬЦЕ ПОВОРОТНОГО КРУГА (як на кресленні, без глухої коробки!)
        double pyTop = PLAT - 0.05D;
        double rRingOut = 2.65D;
        double rRingIn = 1.65D;
        // Потужна опорна обічайка поворотного круга, на якій стоїть башта крана
        ringY(t, rRingOut, rRingIn, PLAT - 0.72D, pyTop);
        // Внутрішній нерухомий стакан (напрямна шахта труби колони)
        ringY(t, rRingIn + 0.08D, rRingIn - 0.16D, PLAT - 2.15D, pyTop);

        // 4 нахилені діагональні ноги (А-подібна піраміда порталу), що зводять навантаження з кутів порталу на опорне кільце башти
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, sx * (xt - 0.05D), yt + 0.10D, sz * (tz - 0.05D),
                    sx * (rRingOut * 0.64D), PLAT - 0.42D, sz * (rRingOut * 0.64D), 0.42D);
                // Бокові зв'язкові підкоси до опорного кільця
                LepGeo.beam(t, sx * (xt - 0.05D), yt + 0.10D, 0.0D,
                    sx * (rRingOut * 0.84D), PLAT - 0.42D, 0.0D, 0.28D);
                LepGeo.beam(t, 0.0D, yt + 0.10D, sz * (tz - 0.05D),
                    0.0D, PLAT - 0.42D, sz * (rRingOut * 0.84D), 0.28D);
            }
        }

        // Прямокутний верхній обхідний настил по периметру опорного кільця
        double deckHalf = 2.75D;
        LepGeo.boxTiled(t, 0.0D, pyTop - 0.08D, deckHalf - 0.34D, deckHalf, 0.08D, 0.34D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, pyTop - 0.08D, -(deckHalf - 0.34D), deckHalf, 0.08D, 0.34D, 0.5D);
        LepGeo.boxTiled(t, deckHalf - 0.34D, pyTop - 0.08D, 0.0D, 0.34D, 0.08D, deckHalf - 0.68D, 0.5D);
        LepGeo.boxTiled(t, -(deckHalf - 0.34D), pyTop - 0.08D, 0.0D, 0.34D, 0.08D, deckHalf - 0.68D, 0.5D);

        t.draw();
    }

    private static void buildPortalDark(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double fx = TileEntityPortCrane.legX(TileEntityPortCrane.LEG_BASE_Y);
        double kz = gauge + TileEntityPortCrane.KNEE_OUT;
        double yk = TileEntityPortCrane.KNEE_Y;
        double yt = TileEntityPortCrane.LEG_TOP_Y;
        double xk = TileEntityPortCrane.legX(yk);
        double xt = TileEntityPortCrane.legX(yt);
        double kneeHz = TileEntityPortCrane.LEG_HALF_Z * 0.94D;

        // 1. Балансирні ходові візки (поз. 15, 16)
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double x = sx * fx, z = sz * gauge;
                LepGeo.box(t, x, RAIL_TOP + 0.58D, z, 1.25D, 0.18D, 0.42D);
                for (int b = -1; b <= 1; b += 2) {
                    double bx = x + b * 0.85D;
                    LepGeo.box(t, bx, RAIL_TOP + 0.34D, z, 0.65D, 0.12D, 0.36D);
                    for (int w = -1; w <= 1; w += 2) {
                        double wx = bx + w * 0.38D;
                        cylinderW(t, wx, RAIL_TOP + 0.18D, z - 0.14D, z + 0.14D, 0.18D, 10);
                        cylinderW(t, wx, RAIL_TOP + 0.18D, z - 0.18D, z - 0.13D, 0.22D, 10);
                    }
                    LepGeo.box(t, bx + b * 0.72D, RAIL_TOP + 0.30D, z, 0.08D, 0.16D, 0.34D);
                }
            }
        }

        // 2. Нижній упорний підп'ятник труби колони та прямокутні перила нижньої галереї (на рівні yk)
        double yLowPlat = yk + 0.38D;
        octPrismY(t, 0.0D, 0.0D, 1.18D, yLowPlat, 0.0D, 0.0D, 0.96D, yLowPlat + 0.85D);
        double lowRail = 2.28D;
        railing(t, -lowRail, yLowPlat, -lowRail, lowRail, yLowPlat, -lowRail, 0.85D, 3);
        railing(t, -lowRail, yLowPlat, lowRail, lowRail, yLowPlat, lowRail, 0.85D, 3);
        railing(t, -lowRail, yLowPlat, -lowRail, -lowRail, yLowPlat, lowRail, 0.85D, 3);
        railing(t, lowRail, yLowPlat, -lowRail, lowRail, yLowPlat, lowRail, 0.85D, 3);

        // 3. Зубчастий вінець поворотного круга зверху опорної обічайки порталу
        octPrismY(t, 0.0D, 0.0D, 1.98D, PLAT - 0.05D, 0.0D, 0.0D, 1.98D, PLAT + 0.22D);

        // 4. Перила верхньої обхідної площадки порталу (з відкритим входом зі сходів на передній лівій стороні)
        double pyTop = PLAT - 0.05D;
        double deckHalf = 2.75D;
        double sx1 = -xt;
        double halfRamp = 0.46D;

        railing(t, -deckHalf, pyTop, -deckHalf, deckHalf, pyTop, -deckHalf, 0.88D, 4);
        railing(t, -deckHalf, pyTop, -deckHalf, -deckHalf, pyTop, deckHalf, 0.88D, 4);
        railing(t, deckHalf, pyTop, -deckHalf, deckHalf, pyTop, deckHalf, 0.88D, 4);
        // Передня грань: розрив шириною ~1.05 м у місці примикання верхнього трапу (sx1 ± halfRamp)
        railing(t, -deckHalf, pyTop, deckHalf, sx1 - halfRamp - 0.06D, pyTop, deckHalf, 0.88D, 1);
        railing(t, sx1 + halfRamp + 0.06D, pyTop, deckHalf, deckHalf, pyTop, deckHalf, 0.88D, 3);

        // 5. ЗОВНІШНІЙ ПІДЙОМ НА ПОРТАЛ: вертикальна драбина -> площадка розвороту -> прямий похилий трап на верхню площадку
        double yBot = RAIL_TOP + 0.55D;
        double yMid = yk + 0.45D;
        double sx0 = -xk;
        double sz0 = kz + kneeHz + 0.56D;
        double sz1 = deckHalf + 0.48D;

        // Нижній майданчик розвороту на рівні коліна
        double platX0 = -fx - 0.72D;
        double platX1 = sx0 + halfRamp + 0.14D;
        double platZ0 = kz + kneeHz - 0.02D;
        double platZ1 = sz0 + halfRamp + 0.22D;
        LepGeo.box(t, (platX0 + platX1) * 0.5D, yMid, (platZ0 + platZ1) * 0.5D,
            (platX1 - platX0) * 0.5D, 0.05D, (platZ1 - platZ0) * 0.5D);

        // Вертикальна драбина з відкритого лівого торця майданчика
        double ladX = platX0;
        double ladZ = (platZ0 + platZ1) * 0.5D;
        double ladHalfW = 0.34D;
        LepGeo.beam(t, ladX, yBot, ladZ - ladHalfW, ladX, yMid + 0.88D, ladZ - ladHalfW, 0.055D);
        LepGeo.beam(t, ladX, yBot, ladZ + ladHalfW, ladX, yMid + 0.88D, ladZ + ladHalfW, 0.055D);
        int rungs = (int) Math.round((yMid - yBot) / 0.34D);
        for (int i = 1; i <= rungs; i++) {
            double ry = yBot + (yMid - yBot) * i / rungs;
            LepGeo.beam(t, ladX, ry, ladZ - ladHalfW, ladX, ry, ladZ + ladHalfW, 0.04D);
        }

        // Перила майданчика розвороту
        railing(t, platX0, yMid, platZ1, platX1, yMid, platZ1, 0.88D, 2);
        railing(t, platX1, yMid, platZ0, platX1, yMid, platZ1, 0.88D, 1);
        railing(t, platX0, yMid, platZ0, platX0, yMid, ladZ - ladHalfW, 0.88D, 1);
        railing(t, platX0, yMid, ladZ + ladHalfW, platX0, yMid, platZ1, 0.88D, 1);

        // Прямий похилий марш сходів зовні порталу до верхньої площадки
        LepGeo.beam(t, sx0 - halfRamp, yMid, sz0, sx1 - halfRamp, pyTop, sz1, 0.065D);
        LepGeo.beam(t, sx0 + halfRamp, yMid, sz0, sx1 + halfRamp, pyTop, sz1, 0.065D);
        railing(t, sx0 - halfRamp, yMid, sz0, sx1 - halfRamp, pyTop, sz1, 0.88D, 3);
        railing(t, sx0 + halfRamp, yMid, sz0, sx1 + halfRamp, pyTop, sz1, 0.88D, 3);

        int steps = 13;
        for (int i = 1; i < steps; i++) {
            double f = (double) i / steps;
            double stX = sx0 + (sx1 - sx0) * f;
            double stY = yMid + (pyTop - yMid) * f;
            double stZ = sz0 + (sz1 - sz0) * f;
            LepGeo.box(t, stX, stY, stZ, halfRamp - 0.03D, 0.035D, 0.16D);
        }

        // Перехідний місток від верху сходів на верхню площадку порталу
        LepGeo.box(t, sx1, pyTop, (sz1 + deckHalf) * 0.5D, halfRamp + 0.06D, 0.05D, Math.abs(sz1 - deckHalf) * 0.5D + 0.08D);
        railing(t, sx1 - halfRamp - 0.04D, pyTop, deckHalf, sx1 - halfRamp - 0.04D, pyTop, sz1, 0.88D, 1);
        railing(t, sx1 + halfRamp + 0.04D, pyTop, deckHalf, sx1 + halfRamp + 0.04D, pyTop, sz1, 0.88D, 1);

        t.draw();
    }

    // ------------------------------------------------------------ ОБЕРТОВА ЧАСТИНА (система u, v, w)

    /** Сіре: поворотний круг, головна рама надбудови, скошені підкоси машинного відділення та консоль кабіни. */
    private static void buildRotGray() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        octPrismY(t, 0.0D, 0.0D, 1.98D, 0.20D, 0.0D, 0.0D, 1.92D, 0.82D);
        LepGeo.boxTiled(t, -1.85D, 0.94D, 0.0D, 5.45D, 0.22D, 2.15D, 0.5D);

        // Консольне розширення передньої рами під кабіну та її сходи
        double cw = CAB_CW;
        double vFloor = CAB_V0 - 0.10D;
        LepGeo.boxTiled(t, 1.85D, 0.94D, 1.48D, 1.55D, 0.22D, 1.52D, 0.5D);

        // Скошені несучі консолі та противаговий ящик під машинним відділенням
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, -1.65D, 0.94D, c * 1.75D, -6.55D, 2.65D, c * 1.75D, 0.32D);
            LepGeo.beam(t, -3.95D, 0.94D, c * 1.75D, -3.95D, 2.65D, c * 1.75D, 0.26D);
        }
        LepGeo.boxTiled(t, -4.35D, 2.75D, 0.0D, 3.05D, 0.18D, 2.35D, 0.5D);
        LepGeo.boxTiled(t, -4.45D, 1.68D, 0.0D, 1.95D, 0.62D, 2.10D, 0.5D);

        // Опорна рама кабіни машиніста
        LepGeo.boxTiled(t, (CAB_U0 + CAB_U1) * 0.5D - 0.35D, vFloor, cw, 1.55D, 0.10D, CAB_HW + 0.18D, 0.5D);
        LepGeo.beam(t, 1.15D, 0.98D, cw - 0.52D, CAB_U1 - 0.35D, vFloor, cw - 0.52D, 0.24D);
        LepGeo.beam(t, 1.15D, 0.98D, cw + 0.52D, CAB_U1 - 0.35D, vFloor, cw + 0.52D, 0.24D);
        LepGeo.beam(t, 0.45D, 2.20D, 1.05D, CAB_U0 + 0.35D, vFloor, cw - 0.45D, 0.20D);

        t.draw();
    }

    /** Фарбоване: труба-колона (вниз до підп'ятника та вгору до шарніра C0) і корпус машинного відділення. */
    private static void buildRotTint() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // Верхня конічна колона башти (поз. 3)
        double top = PortCraneKin.C0V + 0.55D;
        octPrismY(t, 0.0D, 0.0D, 1.48D, 1.02D, -0.32D, 0.0D, 0.86D, top);

        // Нижня конічна труба колони всередині порталу, що спирається на упорний підп'ятник (як на кресленні!)
        double bottomCone = -(PLAT - TileEntityPortCrane.KNEE_Y - 1.22D);
        octPrismY(t, 0.0D, 0.0D, 1.42D, 0.20D, 0.0D, 0.0D, 0.68D, bottomCone);

        // Кузов машинного відділення (поз. 2) з ребристими бортами та даховою надбудовою
        LepGeo.boxTiled(t, -3.95D, 4.18D, 0.0D, 2.35D, 1.25D, 2.20D, 0.5D);
        LepGeo.boxTiled(t, -3.95D, 5.48D, 0.0D, 2.48D, 0.08D, 2.32D, 0.5D);
        LepGeo.boxTiled(t, -3.65D, 5.72D, 0.0D, 1.35D, 0.16D, 1.15D, 0.5D);

        // Головка колони під шарніри коромисла C0, стріли B0 та механізму вильоту L0
        LepGeo.box(t, PortCraneKin.C0U, PortCraneKin.C0V, 0.0D, 0.98D, 0.72D, 1.14D);
        LepGeo.box(t, PortCraneKin.C0U + 0.42D, PortCraneKin.C0V - 0.65D, 0.0D, 0.65D, 0.30D, 0.98D);

        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, PortCraneKin.B0U - 0.25D, PortCraneKin.B0V, c * 0.92D, 0.85D, 0.56D, 0.16D);
        }

        LepGeo.box(t, PortCraneKin.L0U - 0.28D, PortCraneKin.L0V, 0.0D, 0.65D, 0.45D, 0.66D);

        t.draw();
    }

    /** Темне: вертикальна драбина башти зі страхувальними півкільцями + бічні площадки, бокова драбина на дах, шарніри. */
    private static void buildRotDark() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        cylinderW(t, PortCraneKin.B0U, PortCraneKin.B0V, -1.12D, 1.12D, 0.18D, 10);
        cylinderW(t, PortCraneKin.C0U, PortCraneKin.C0V, -1.28D, 1.28D, 0.21D, 10);
        cylinderW(t, PortCraneKin.L0U, PortCraneKin.L0V, -0.74D, 0.74D, 0.17D, 10);
        cylinderW(t, PortCraneKin.C0U + 0.65D, PortCraneKin.C0V + 0.62D, -0.40D, 0.40D, 0.38D, 12);

        // 1. ВЕРТИКАЛЬНА ДРАБИНА БАШТИ ЗІ СТРАХУВАЛЬНИМИ ПІВКІЛЬЦЯМИ ТА ВИНОСНИМИ БІЧНИМИ ПЛОЩАДКАМИ
        double ladU = 0.55D;
        double ladW = -1.85D;
        double ladHalf = 0.28D;
        double topPlatV = 14.05D;
        double hoopRadius = 0.58D;
        double[] tierV = { 9.10D, topPlatV };

        LepGeo.beam(t, ladU - ladHalf, 2.95D, ladW, ladU - ladHalf, topPlatV + 0.85D, ladW, 0.045D);
        LepGeo.beam(t, ladU + ladHalf, 2.95D, ladW, ladU + ladHalf, topPlatV + 0.85D, ladW, 0.045D);
        int towerRungs = 32;
        for (int i = 1; i < towerRungs; i++) {
            double lv = 2.95D + (topPlatV - 2.95D) * i / towerRungs;
            LepGeo.beam(t, ladU - ladHalf, lv, ladW, ladU + ladHalf, lv, ladW, 0.032D);
        }

        // Страхувальні півкільця безпеки (з розривами навпроти виходів на яруси)
        for (double hv = 5.40D; hv <= topPlatV + 0.40D; hv += 0.85D) {
            boolean nearExit = false;
            for (int i = 0; i < tierV.length; i++) {
                if (hv >= tierV[i] - 0.15D && hv <= tierV[i] + 1.45D) {
                    nearExit = true;
                    break;
                }
            }
            if (!nearExit) {
                ladderSafetyHoop(t, ladU, hv, ladW, hoopRadius);
            }
        }
        // Вертикальні смуги страхувального огородження драбини
        double[][] hoopRanges = { { 5.40D, tierV[0] - 0.25D }, { tierV[0] + 1.50D, tierV[1] - 0.25D } };
        for (int r = 0; r < hoopRanges.length; r++) {
            double v0 = hoopRanges[r][0], v1 = hoopRanges[r][1];
            LepGeo.beam(t, ladU, v0, ladW - hoopRadius, ladU, v1, ladW - hoopRadius, 0.025D);
            LepGeo.beam(t, ladU - 0.36D, v0, ladW - hoopRadius * 0.55D, ladU - 0.36D, v1, ladW - hoopRadius * 0.55D, 0.025D);
            LepGeo.beam(t, ladU + 0.36D, v0, ladW - hoopRadius * 0.55D, ladU + 0.36D, v1, ladW - hoopRadius * 0.55D, 0.025D);
        }

        for (int i = 0; i < tierV.length; i++) {
            double tv = tierV[i];
            double uMin = -1.75D;
            double uMax = 1.25D;
            double wMin = -1.78D;
            double wMax = 1.65D;

            // Основна робоча площадка навколо башти
            LepGeo.box(t, (uMin + uMax) * 0.5D, tv, (wMin + wMax) * 0.5D,
                (uMax - uMin) * 0.5D, 0.05D, (wMax - wMin) * 0.5D);

            // Додаткова виносна площадка збоку драбини для вільного переходу на ярус
            double sideU0 = ladU + ladHalf + 0.02D;
            double sideU1 = 1.92D;
            double sideW0 = ladW - 0.38D;
            double sideW1 = wMin + 0.25D;
            LepGeo.box(t, (sideU0 + sideU1) * 0.5D, tv, (sideW0 + sideW1) * 0.5D,
                (sideU1 - sideU0) * 0.5D, 0.05D, (sideW1 - sideW0) * 0.5D);
            railing(t, sideU0, tv + 0.05D, sideW0, sideU1, tv + 0.05D, sideW0, 0.82D, 1);
            railing(t, sideU1, tv + 0.05D, sideW0, sideU1, tv + 0.05D, wMin, 0.82D, 1);

            // Перила основної площадки з відкритим переходом від бічної площадки
            railing(t, uMin, tv + 0.05D, wMax, uMax, tv + 0.05D, wMax, 0.82D, 3);
            railing(t, uMin, tv + 0.05D, wMin, uMin, tv + 0.05D, wMax, 0.82D, 3);
            railing(t, uMax, tv + 0.05D, wMin, uMax, tv + 0.05D, wMax, 0.82D, 3);
            railing(t, uMin, tv + 0.05D, wMin, ladU - ladHalf - 0.04D, tv + 0.05D, wMin, 0.82D, 2);
        }

        // 2. ДРАБИНА З ПОВОРОТНОЇ РАМИ НА ПАЛУБУ МАШИННОГО ВІДДІЛЕННЯ + ДРАБИНА НА ДАХ ЗБОКУ ВІД ДВЕРЕЙ
        double frameTopY = 1.05D;
        double deckY = 2.93D;
        double mLadU = -2.25D;
        double mLadW = -2.02D;
        LepGeo.beam(t, mLadU - 0.26D, frameTopY, mLadW, mLadU - 0.26D, deckY + 0.90D, mLadW, 0.045D);
        LepGeo.beam(t, mLadU + 0.26D, frameTopY, mLadW, mLadU + 0.26D, deckY + 0.90D, mLadW, 0.045D);
        for (int i = 1; i <= 5; i++) {
            double ry = frameTopY + (deckY - frameTopY) * i / 5.0D;
            LepGeo.beam(t, mLadU - 0.26D, ry, mLadW, mLadU + 0.26D, ry, mLadW, 0.035D);
        }
        LepGeo.box(t, mLadU, deckY, -2.14D, 0.36D, 0.04D, 0.16D);

        // Вікна, заводські таблички TAKRAF / KRANBAU EBERSWALDE та задні двері машинного відділення
        for (int c = -1; c <= 1; c += 2) {
            double wz = c * 2.21D;
            LepGeo.box(t, -2.75D, 4.35D, wz, 0.52D, 0.48D, 0.02D);
            LepGeo.box(t, -4.85D, 4.35D, wz, 0.52D, 0.48D, 0.02D);
            LepGeo.box(t, -3.80D, 3.85D, wz, 0.85D, 0.22D, 0.03D);
        }
        LepGeo.box(t, -6.31D, 4.00D, 0.0D, 0.02D, 0.92D, 0.48D);

        // Перила заднього балкона машинного відділення
        railing(t, -7.35D, deckY, -2.28D, -7.35D, deckY, 2.28D, 0.95D, 4);
        railing(t, -7.35D, deckY, -2.28D, mLadU - 0.36D, deckY, -2.28D, 0.95D, 4);
        railing(t, mLadU + 0.36D, deckY, -2.28D, -1.35D, deckY, -2.28D, 0.95D, 1);
        railing(t, -7.35D, deckY, 2.28D, -1.35D, deckY, 2.28D, 0.95D, 5);

        // Драбина на дах машинного відділення збоку на лівому борту (не перекриває двері!)
        double roofY = 5.56D;
        double rLadU = -5.75D;
        double rLadW = -2.28D;
        LepGeo.beam(t, rLadU - 0.26D, deckY, rLadW, rLadU - 0.26D, roofY + 0.85D, rLadW, 0.045D);
        LepGeo.beam(t, rLadU + 0.26D, deckY, rLadW, rLadU + 0.26D, roofY + 0.85D, rLadW, 0.045D);
        for (int i = 1; i <= 7; i++) {
            double ry = deckY + (roofY - deckY) * i / 7.0D;
            LepGeo.beam(t, rLadU - 0.26D, ry, rLadW, rLadU + 0.26D, ry, rLadW, 0.035D);
        }
        railing(t, -6.35D, roofY, -2.22D, rLadU - 0.36D, roofY, -2.22D, 0.85D, 1);
        railing(t, rLadU + 0.36D, roofY, -2.22D, -1.55D, roofY, -2.22D, 0.85D, 3);
        railing(t, -6.35D, roofY, 2.22D, -1.55D, roofY, 2.22D, 0.85D, 4);
        railing(t, -6.35D, roofY, -2.22D, -6.35D, roofY, 2.22D, 0.85D, 4);

        t.draw();
    }

    // ------------------------------------------------------------ СТРІЛОВА СИСТЕМА (поз. 4, 6, 7, 8, 10, 14)

    private static void buildBoomTint(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu = s[PortCraneKin.TU], tv = s[PortCraneKin.TV];

        // 1. Стріла (поз. 7)
        for (int c = -1; c <= 1; c += 2) {
            seamlessTaperBeam(t, PortCraneKin.B0U, PortCraneKin.B0V, j1u, j1v, c * 0.62D, 0.44D, 0.72D, 1.12D, 0.80D);
        }
        for (int i = 1; i < 6; i++) {
            double f = i / 6.0D;
            double pu = PortCraneKin.B0U + (j1u - PortCraneKin.B0U) * f;
            double pv = PortCraneKin.B0V + (j1v - PortCraneKin.B0V) * f;
            LepGeo.beam(t, pu, pv, -0.62D, pu, pv, 0.62D, 0.36D);
        }

        // Технологічна площадка обслуговування головного шарніра J1
        LepGeo.box(t, j1u - 0.15D, j1v - 0.42D, 0.0D, 0.72D, 0.06D, 1.15D);

        // 2. Хобот / гусьок (поз. 6)
        for (int c = -1; c <= 1; c += 2) {
            double w = c * 0.52D;
            seamlessTaperBeam(t, j2u, j2v, tu, tv, w, 0.40D, 1.02D, 0.70D, 0.38D);
            LepGeo.beam(t, j1u, j1v, w, j2u, j2v, w, 0.62D);
            double midTu = tu + (j1u - tu) * 0.46D;
            double midTv = tv + (j1v - tv) * 0.46D + 0.04D;
            LepGeo.beam(t, j1u, j1v, w, midTu, midTv, w, 0.36D);
        }
        LepGeo.beam(t, j2u, j2v, -0.52D, j2u, j2v, 0.52D, 0.50D);
        LepGeo.beam(t, j1u, j1v, -0.52D, j1u, j1v, 0.52D, 0.46D);
        LepGeo.beam(t, tu, tv, -0.52D, tu, tv, 0.52D, 0.36D);

        // 3. Відтяжка-коромисло (поз. 8) зі сходами та перилами
        walkwayBeam(t, PortCraneKin.C0U, PortCraneKin.C0V, j2u, j2v, 0.64D, 0.65D);

        // 4. Хвіст коромисла та барабанна противага (поз. 10)
        double[] k = PortCraneKin.tailEnd(s);
        walkwayBeam(t, PortCraneKin.C0U, PortCraneKin.C0V, k[0], k[1], 0.64D, 0.62D);
        LepGeo.beam(t, k[0], k[1], -0.95D, k[0], k[1], 0.95D, 0.44D);
        cylinderW(t, k[0], k[1] - 0.15D, -1.42D, 1.42D, 1.08D, 20);
        cylinderW(t, k[0], k[1] - 0.15D, -1.50D, -1.42D, 1.15D, 20);
        cylinderW(t, k[0], k[1] - 0.15D, 1.42D, 1.50D, 1.15D, 20);

        t.draw();
    }

    private static void buildBoomDark(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu = s[PortCraneKin.TU], tv = s[PortCraneKin.TV];

        cylinderW(t, j1u, j1v, -0.86D, 0.86D, 0.19D, 10);
        cylinderW(t, j2u, j2v, -0.86D, 0.86D, 0.19D, 10);

        cylinderW(t, j2u, j2v + 0.42D, -0.30D, 0.30D, 0.34D, 12);
        cylinderW(t, tu, tv - 0.18D, -0.28D, 0.28D, 0.32D, 12);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, tu, tv - 0.16D, c * 0.32D, 0.28D, 0.34D, 0.04D);
        }

        // Перила майданчика шарніра J1
        double topPv = j1v - 0.36D;
        railing(t, j1u - 0.82D, topPv, -1.10D, j1u + 0.52D, topPv, -1.10D, 0.82D, 2);
        railing(t, j1u - 0.82D, topPv, 1.10D, j1u + 0.52D, topPv, 1.10D, 0.82D, 2);
        railing(t, j1u + 0.52D, topPv, -1.10D, j1u + 0.52D, topPv, 1.10D, 0.82D, 2);

        // Механізм зміни вильоту (поз. 14)
        double[] m = PortCraneKin.boomLuffPoint(s);
        double du = m[0] - PortCraneKin.L0U;
        double dv = m[1] - PortCraneKin.L0V;
        double dist = Math.sqrt(du * du + dv * dv);
        if (dist > 0.1D) {
            double dirU = du / dist;
            double dirV = dv / dist;
            double sleeveEndU = PortCraneKin.L0U + dirU * 4.1D;
            double sleeveEndV = PortCraneKin.L0V + dirV * 4.1D;
            LepGeo.beam(t, PortCraneKin.L0U, PortCraneKin.L0V, 0.0D, sleeveEndU, sleeveEndV, 0.0D, 0.46D);
            LepGeo.beam(t, PortCraneKin.L0U, PortCraneKin.L0V, 0.0D, m[0], m[1], 0.0D, 0.28D);
        }
        cylinderW(t, m[0], m[1], -0.76D, 0.76D, 0.16D, 10);

        // Перила вздовж коромисла
        double[] k = PortCraneKin.tailEnd(s);
        double offV = 0.36D;
        railing(t, PortCraneKin.C0U, PortCraneKin.C0V + offV, -0.66D, j2u, j2v + offV, -0.66D, 0.82D, 8);
        railing(t, PortCraneKin.C0U, PortCraneKin.C0V + offV, 0.66D, j2u, j2v + offV, 0.66D, 0.82D, 8);
        railing(t, k[0], k[1] + offV, -0.66D, PortCraneKin.C0U, PortCraneKin.C0V + offV, -0.66D, 0.82D, 4);
        railing(t, k[0], k[1] + offV, 0.66D, PortCraneKin.C0U, PortCraneKin.C0V + offV, 0.66D, 0.82D, 4);

        t.draw();
    }

    // ------------------------------------------------------------ КАБІНА ОПЕРАТОРА (поз. 12)

    private static void drawCab(boolean open, boolean dark) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double uBack = CAB_U0;
        double uBotFront = CAB_U1 - 0.35D;
        double uTopFront = CAB_U1 + 0.30D;
        double vBot = CAB_V0;
        double vMid = CAB_V0 + 0.92D;
        double vTop = CAB_V1;
        double cw = CAB_CW;
        double w0 = cw - CAB_HW;
        double w1 = cw + CAB_HW;

        if (!dark) {
            LepGeo.boxTiled(t, (uBack + uBotFront) * 0.5D, vBot + 0.04D, cw, (uBotFront - uBack) * 0.5D, 0.05D, CAB_HW, 0.5D);
            LepGeo.boxTiled(t, (uBack + uTopFront) * 0.5D, vTop, cw, (uTopFront - uBack) * 0.5D + 0.06D, 0.07D, CAB_HW + 0.06D, 0.5D);
            LepGeo.boxTiled(t, uBack + 0.05D, (vBot + vTop) * 0.5D, cw, 0.05D, (vTop - vBot) * 0.5D, CAB_HW, 0.5D);

            for (int c = -1; c <= 1; c += 2) {
                double w = cw + c * (CAB_HW - 0.04D);
                LepGeo.beam(t, uBack + 0.05D, vBot, w, uBack + 0.05D, vTop, w, 0.065D);
                LepGeo.beam(t, uBotFront, vBot, w, uBotFront, vMid, w, 0.065D);
                LepGeo.beam(t, uBotFront, vMid, w, uTopFront, vTop, w, 0.065D);
            }
            LepGeo.beam(t, uBotFront, vMid, w0, uBotFront, vMid, w1, 0.065D);
            LepGeo.beam(t, uTopFront, vTop, w0, uTopFront, vTop, w1, 0.075D);

            if (!open) {
                LepGeo.boxTiled(t, uBotFront - 0.03D, (vBot + vMid) * 0.5D, cw, 0.04D, (vMid - vBot) * 0.5D, CAB_HW, 0.5D);
                for (int c = -1; c <= 1; c += 2) {
                    LepGeo.boxTiled(t, (uBack + uBotFront) * 0.5D, (vBot + vMid) * 0.5D, cw + c * (CAB_HW - 0.03D),
                        (uBotFront - uBack) * 0.5D, (vMid - vBot) * 0.5D, 0.04D, 0.5D);
                }
            }
        } else {
            double catY = vBot - 0.14D;
            double frameTopY = 1.05D;
            LepGeo.box(t, (uBack + uBotFront) * 0.5D - 0.15D, catY, cw - 0.10D, 1.55D, 0.04D, CAB_HW + 0.42D);

            // Сходи з поворотної рами на обхідний майданчик кабіни оператора
            double stW = w0 - 0.34D;
            double stU0 = 1.05D;
            double stU1 = uBack + 0.45D;
            LepGeo.box(t, (stU0 + stU1) * 0.5D + 0.10D, catY, stW, 0.45D, 0.04D, 0.34D);
            LepGeo.beam(t, stU0, frameTopY, stW - 0.28D, stU1, catY, stW - 0.28D, 0.055D);
            LepGeo.beam(t, stU0, frameTopY, stW + 0.28D, stU1, catY, stW + 0.28D, 0.055D);
            railing(t, stU0, frameTopY, stW - 0.28D, stU1, catY, stW - 0.28D, 0.78D, 2);
            railing(t, stU0, frameTopY, stW + 0.28D, stU1, catY, stW + 0.28D, 0.78D, 2);
            for (int i = 1; i <= 6; i++) {
                double f = i / 7.0D;
                double su = stU0 + (stU1 - stU0) * f;
                double sv = frameTopY + (catY - frameTopY) * f;
                LepGeo.box(t, su, sv, stW, 0.10D, 0.025D, 0.26D);
            }

            // Перила майданчика кабіни з відкритим входом зі сходів
            railing(t, stU1 + 0.35D, catY, w0 - 0.04D, uBotFront + 0.15D, catY, w0 - 0.04D, 0.78D, 2);
            railing(t, uBack - 0.15D, catY, w1 + 0.25D, uBotFront + 0.15D, catY, w1 + 0.25D, 0.78D, 3);
            railing(t, uBotFront + 0.15D, catY, w0 - 0.04D, uBotFront + 0.15D, catY, w1 + 0.25D, 0.78D, 2);

            for (int c = -1; c <= 1; c += 2) {
                LepGeo.box(t, uBotFront - 0.36D, vBot + 0.42D, cw + c * 0.44D, 0.18D, 0.38D, 0.20D);
            }
        }

        t.draw();
    }

    private static void drawGlass() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double uBack = CAB_U0 + 0.12D;
        double uBotFront = CAB_U1 - 0.35D;
        double uTopFront = CAB_U1 + 0.30D;
        double vMid = CAB_V0 + 0.93D;
        double vTop = CAB_V1 - 0.05D;
        double cw = CAB_CW;
        double w0 = cw - (CAB_HW - 0.02D);
        double w1 = cw + (CAB_HW - 0.02D);

        t.setNormal(0.92F, -0.38F, 0.0F);
        t.addVertexWithUV(uBotFront, vMid, w0, 0, 1);
        t.addVertexWithUV(uTopFront, vTop, w0, 0, 0);
        t.addVertexWithUV(uTopFront, vTop, w1, 1, 0);
        t.addVertexWithUV(uBotFront, vMid, w1, 1, 1);

        for (int c = -1; c <= 1; c += 2) {
            double w = cw + c * (CAB_HW - 0.02D);
            t.setNormal(0.0F, 0.0F, (float) c);
            if (c > 0) {
                t.addVertexWithUV(uBotFront, vMid, w, 0, 1);
                t.addVertexWithUV(uTopFront, vTop, w, 0, 0);
                t.addVertexWithUV(uBack, vTop, w, 1, 0);
                t.addVertexWithUV(uBack, vMid, w, 1, 1);
            } else {
                t.addVertexWithUV(uBack, vMid, w, 0, 1);
                t.addVertexWithUV(uBack, vTop, w, 0, 0);
                t.addVertexWithUV(uTopFront, vTop, w, 1, 0);
                t.addVertexWithUV(uBotFront, vMid, w, 1, 1);
            }
        }

        t.draw();
    }

    // ------------------------------------------------------------ ПОЛІСПАСТ І ГАКОВА ПІДВІСКА

    private static void drawRopesAndHook(double[] sol, double hy) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j2u = sol[PortCraneKin.J2U], j2v = sol[PortCraneKin.J2V];
        double tu = sol[PortCraneKin.TU], tv = sol[PortCraneKin.TV];

        double colSheaveU = PortCraneKin.C0U + 0.65D;
        double colSheaveV = PortCraneKin.C0V + 0.96D;
        double j2SheaveU = j2u;
        double j2SheaveV = j2v + 0.72D;
        double tipSheaveU = tu;
        double tipSheaveV = tv - 0.18D;

        for (int c = -1; c <= 1; c += 2) {
            double w = c * 0.14D;
            LepGeo.beam(t, -2.5D, 5.2D, w, colSheaveU, colSheaveV, w, 0.045D);
            LepGeo.beam(t, colSheaveU, colSheaveV, w, j2SheaveU, j2SheaveV, w, 0.045D);
            LepGeo.beam(t, j2SheaveU, j2SheaveV, w, tipSheaveU, tipSheaveV, w, 0.045D);
        }

        double hookTop = hy + TileEntityPortCrane.HOOK_TIP_DROP - PLAT;
        double ropeTop = tipSheaveV - 0.25D;
        if (hookTop < ropeTop - 0.15D) {
            LepGeo.beam(t, tu - 0.14D, ropeTop, -0.08D, tu - 0.14D, hookTop, -0.08D, 0.05D);
            LepGeo.beam(t, tu + 0.14D, ropeTop, -0.08D, tu + 0.14D, hookTop, -0.08D, 0.05D);
            LepGeo.beam(t, tu - 0.14D, ropeTop, 0.08D, tu - 0.14D, hookTop, 0.08D, 0.05D);
            LepGeo.beam(t, tu + 0.14D, ropeTop, 0.08D, tu + 0.14D, hookTop, 0.08D, 0.05D);
        }

        cylinderW(t, tu, hookTop - 0.24D, -0.18D, 0.18D, 0.24D, 12);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, tu, hookTop - 0.26D, c * 0.22D, 0.24D, 0.28D, 0.04D);
        }
        LepGeo.box(t, tu, hookTop - 0.58D, 0.0D, 0.20D, 0.08D, 0.26D);
        LepGeo.beam(t, tu, hookTop - 0.64D, 0.0D, tu, hookTop - 0.82D, 0.0D, 0.11D);
        LepGeo.beam(t, tu, hookTop - 0.82D, 0.0D, tu + 0.18D, hookTop - 0.96D, 0.0D, 0.10D);
        LepGeo.beam(t, tu + 0.18D, hookTop - 0.96D, 0.0D, tu - 0.04D, hookTop - 1.04D, 0.0D, 0.10D);
        LepGeo.beam(t, tu - 0.04D, hookTop - 1.04D, 0.0D, tu - 0.18D, hookTop - 0.90D, 0.0D, 0.08D);

        t.draw();
    }
}