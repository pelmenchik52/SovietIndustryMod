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
 * Деталізована модель портового портального крана типу «Кондор» (VEB Kranbau Eberswalde / TAKRAF).
 */
@SideOnly(Side.CLIENT)
public class ModelPortCrane {

    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation CABIN = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");

    /** Сірий метал порталу та опорних металоконструкцій. */
    private static final float GR = 0.55F, GG = 0.60F, GB = 0.64F;

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double PLAT = PortCraneKin.PLAT;

    /** Габарити кабіни оператора в обертовій системі (винесена вперед і вбік від осі стріли без перетину з шарніром). */
    private static final double CAB_U0 = 1.45D, CAB_U1 = 3.95D;
    private static final double CAB_V0 = TileEntityPortCrane.CAB_FLOOR_V;
    private static final double CAB_V1 = CAB_V0 + 2.45D;
    private static final double CAB_CW = TileEntityPortCrane.SEAT_W;
    private static final double CAB_HW = 0.85D;

    private final Map<Integer, Integer> portalLists = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> boomLists = new HashMap<Integer, Integer>();
    private int rotBase = -1;

    // ------------------------------------------------------------ вхідний метод рендера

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

        // 1. Сірий метал: портал, кільцеві обічайки, рама поворотної частини
        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(pid.intValue());

        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, PLAT, 0.0D);
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glCallList(rotBase);

        // 2. Фарбована надбудова: колона, машинне відділення, кабіна, стріла, хобот, коромисло
        GL11.glColor3f(r, g, b);
        GL11.glCallList(rotBase + 1);
        GL11.glCallList(bid.intValue());
        drawCab(cabOpen, false);

        // 3. Темні металеві елементи: шарніри, механізм вильоту, шківки, троси, галереї та перила, гак
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(DARK);
        GL11.glCallList(rotBase + 2);
        GL11.glCallList(bid.intValue() + 1);
        drawCab(cabOpen, true);
        drawRopesAndHook(sol, hy);

        // 4. Панорамне скло кабіни (якщо вид не від першої особи з кабіни)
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

        // 5. Темні деталі порталу: візки, колеса, зовнішні сходи, кругові перила, підп'ятник
        mc.renderEngine.bindTexture(DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(pid.intValue() + 1);
    }

    // ------------------------------------------------------------ геометричні примітиви

    /** Усічена чотиригранна піраміда (нога порталу). */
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

    /** Багатогранний конус/циліндр уздовж осі Y з верхньою та нижньою кришками. */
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

    /** Порожнисте кільце (обічайка верхнього та проміжного поворотного пояса порталу). */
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

    /** Горизонтальний циліндр уздовж осі W (для барабанів та шківів). */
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

    /** Кругове огородження (перила) навколо кільця порталу. */
    private static void circleRailing(Tessellator t, double r, double y, double height, double gapStartDeg, double gapEndDeg) {
        int segs = 28;
        for (int i = 0; i < segs; i++) {
            double deg0 = 360.0D * i / segs;
            double deg1 = 360.0D * (i + 1) / segs;
            double mid = (deg0 + deg1) * 0.5D;
            if (mid >= gapStartDeg && mid <= gapEndDeg) continue;
            double a0 = Math.toRadians(deg0), a1 = Math.toRadians(deg1);
            double x0 = Math.cos(a0) * r, z0 = Math.sin(a0) * r;
            double x1 = Math.cos(a1) * r, z1 = Math.sin(a1) * r;
            LepGeo.beam(t, x0, y + height, z0, x1, y + height, z1, 0.05D);
            LepGeo.beam(t, x0, y + height * 0.52D, z0, x1, y + height * 0.52D, z1, 0.038D);
            LepGeo.beam(t, x0, y, z0, x0, y + height, z0, 0.045D);
        }
    }

    /** Секція огородження (перила): верхній та середній поручні + вертикальні стійки. */
    private static void railing(Tessellator t, double x1, double y1, double z1,
                                double x2, double y2, double z2, double height, int posts) {
        LepGeo.beam(t, x1, y1 + height, z1, x2, y2 + height, z2, 0.055D);
        LepGeo.beam(t, x1, y1 + height * 0.52D, z1, x2, y2 + height * 0.52D, z2, 0.04D);
        int n = Math.max(1, posts);
        for (int i = 0; i <= n; i++) {
            double f = (double) i / n;
            double px = x1 + (x2 - x1) * f;
            double py = y1 + (y2 - y1) * f;
            double pz = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, px, py + height, pz, 0.05D);
        }
    }

    /** Коромисло з драбиною-трапом, перилами та боковими настилами. */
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

    /**
     * Безшовна профільована коробчата балка зі змінним перерізом (th1 -> thMid -> th2).
     */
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

    // ------------------------------------------------------------ ПОРТАЛ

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

        double botHx = hx * 0.85D;
        double botHz = hz * 0.90D;
        double kneeHx = hx * 0.82D;
        double kneeHz = hz * 0.96D;
        double topHx = hx * 0.65D;
        double topHz = hz * 0.78D;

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
            LepGeo.boxTiled(t, sx * xk, yk - 0.12D, 0.0D, kneeHx - 0.08D, 0.62D, kz - kneeHz * 0.25D, 0.5D);
            LepGeo.boxTiled(t, sx * xt, yt + 0.08D, 0.0D, topHx - 0.08D, 0.48D, tz - topHz * 0.20D, 0.5D);
        }

        // Поздовжні балки порталу вздовж колії + V-подібний розкіс знизу
        for (int sz = -1; sz <= 1; sz += 2) {
            double zBeam = sz * (kz - 0.10D);
            double zBot = sz * gauge;
            double bx0 = TileEntityPortCrane.legX(y0);
            LepGeo.boxTiled(t, 0.0D, y0 + 0.55D, zBot, bx0, 0.28D, botHz * 0.62D, 0.5D);
            LepGeo.boxTiled(t, 0.0D, yk - 0.12D, zBeam, xk, 0.58D, kneeHz * 0.72D, 0.5D);
            LepGeo.beam(t, 0.0D, y0 + 0.65D, zBot, -xk * 0.72D, yk - 0.35D, zBeam, 0.36D);
            LepGeo.beam(t, 0.0D, y0 + 0.65D, zBot, xk * 0.72D, yk - 0.35D, zBeam, 0.36D);
            LepGeo.boxTiled(t, 0.0D, yt + 0.08D, sz * (tz - 0.06D), xt, 0.45D, topHz * 0.65D, 0.5D);
        }

        // Нижня хрестовина упорного підшипника колони
        LepGeo.boxTiled(t, 0.0D, yk - 0.12D, 0.0D, xk + 0.15D, 0.58D, 1.35D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, yk - 0.12D, 0.0D, 1.35D, 0.58D, kz - kneeHz * 0.25D, 0.5D);

        // Кругла платформа навколо нижнього підп'ятника (щоб кругові перила стояли на ній, а не в повітрі)
        ringY(t, 2.35D, 0.95D, yk + 0.15D, yk + 0.42D);

        // ВЕРХНЯ КІЛЬЦЕВА ОБІЧАЙКА ПОРТАЛУ ТА ПРОМІЖНЕ КІЛЬЦЕ
        double rUpperOut = 3.25D;
        double rUpperIn = 1.95D;
        ringY(t, rUpperOut, rUpperIn, PLAT - 0.75D, PLAT - 0.05D);
        octPrismY(t, 0.0D, 0.0D, rUpperIn + 0.06D, PLAT - 2.35D, 0.0D, 0.0D, rUpperIn + 0.06D, PLAT - 0.05D);

        double rMidOut = 2.75D;
        ringY(t, rMidOut, rUpperIn - 0.05D, PLAT - 2.75D, PLAT - 2.35D);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, sx * (xt + 0.25D), yt - 0.25D, sz * (tz + 0.25D),
                    sx * (rMidOut * 0.68D), PLAT - 2.55D, sz * (rMidOut * 0.68D), 0.34D);
            }
        }

        t.draw();
    }

    private static void buildPortalDark(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double fx = TileEntityPortCrane.legX(TileEntityPortCrane.LEG_BASE_Y);
        double tz = TileEntityPortCrane.topZ(gauge);
        double kz = gauge + TileEntityPortCrane.KNEE_OUT;
        double yk = TileEntityPortCrane.KNEE_Y;
        double yt = TileEntityPortCrane.LEG_TOP_Y;
        double xk = TileEntityPortCrane.legX(yk);
        double xt = TileEntityPortCrane.legX(yt);
        double kneeHz = TileEntityPortCrane.LEG_HALF_Z * 0.96D;

        // 1. Балансирні ходові візки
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

        // 2. Нижній підп'ятник і кругові перила навколо нього на круглій платформі
        octPrismY(t, 0.0D, 0.0D, 1.15D, yk + 0.42D, 0.0D, 0.0D, 0.95D, yk + 1.15D);
        circleRailing(t, 2.25D, yk + 0.42D, 0.85D, 75.0D, 105.0D);

        // 3. Зубчастий вінець поворотного круга зверху обічайки порталу
        octPrismY(t, 0.0D, 0.0D, 2.12D, PLAT - 0.05D, 0.0D, 0.0D, 2.12D, PLAT + 0.22D);

        // 4. Кругові перила на верхній кільцевій площадці порталу (без жодних перетинів із баштою)
        double rUpperOut = 3.25D;
        circleRailing(t, rUpperOut - 0.08D, PLAT - 0.05D, 0.85D, 76.0D, 104.0D);

        // 5. ЗОВНІШНІ СХОДИ ВЗДОВЖ ПОХИЛОЇ ОПОРИ ПОРТАЛУ (як на кресленні та фото)
        double outerZ = kz + kneeHz + 0.38D;
        double xBot = -fx - 0.35D;
        double yBot = RAIL_TOP + 0.55D;
        double yMid = yk + 0.45D;

        // Вертикальна драбина зовні ноги від візка до рівня коліна
        LepGeo.beam(t, xBot - 0.28D, yBot, outerZ, xBot - 0.28D, yMid + 0.88D, outerZ, 0.055D);
        LepGeo.beam(t, xBot + 0.28D, yBot, outerZ, xBot + 0.28D, yMid + 0.88D, outerZ, 0.055D);
        int rungs = (int) Math.round((yMid - yBot) / 0.34D);
        for (int i = 1; i <= rungs; i++) {
            double ry = yBot + (yMid - yBot) * i / rungs;
            LepGeo.beam(t, xBot - 0.28D, ry, outerZ, xBot + 0.28D, ry, outerZ, 0.04D);
        }

        // Проміжний зовнішній майданчик на рівні коліна
        double midZ0 = kz + kneeHz - 0.05D;
        double midZ1 = outerZ + 0.34D;
        double midZ = (midZ0 + midZ1) * 0.5D;
        LepGeo.box(t, xBot + 0.30D, yMid, midZ, 0.72D, 0.05D, (midZ1 - midZ0) * 0.5D);
        railing(t, xBot - 0.42D, yMid, midZ1, xBot + 1.02D, yMid, midZ1, 0.88D, 2);
        railing(t, xBot - 0.42D, yMid, midZ0, xBot - 0.42D, yMid, midZ1, 0.88D, 1);

        // Похилий трап, що піднімається вздовж похилої грані ноги (-X, +Z) на верхнє кільце
        double sx0 = -xk + 0.15D;
        double sz0 = kz + kneeHz + 0.18D;
        double sx1 = -xt + 0.15D;
        double sz1 = tz + 0.82D;
        double pyTop = PLAT - 0.05D;

        // Перехідний місток від зовнішнього майданчика до низу похилого трапу
        LepGeo.box(t, (xBot + 0.30D + sx0) * 0.5D, yMid, (midZ + sz0) * 0.5D, 0.55D, 0.05D, 0.45D);

        // Косоури похилого трапу (нахилені вздовж ноги порталу)
        LepGeo.beam(t, sx0 - 0.28D, yMid, sz0, sx1 - 0.28D, pyTop, sz1, 0.06D);
        LepGeo.beam(t, sx0 + 0.28D, yMid, sz0, sx1 + 0.28D, pyTop, sz1, 0.06D);
        railing(t, sx0 - 0.28D, yMid, sz0, sx1 - 0.28D, pyTop, sz1, 0.88D, 3);
        railing(t, sx0 + 0.28D, yMid, sz0, sx1 + 0.28D, pyTop, sz1, 0.88D, 3);

        int steps = 12;
        for (int i = 1; i < steps; i++) {
            double f = (double) i / steps;
            double stX = sx0 + (sx1 - sx0) * f;
            double stY = yMid + (pyTop - yMid) * f;
            double stZ = sz0 + (sz1 - sz0) * f;
            LepGeo.box(t, stX, stY, stZ, 0.26D, 0.03D, 0.14D);
        }

        // Короткий верхній місток від кінця похилого трапу до верхньої кільцевої галереї
        LepGeo.box(t, sx1 * 0.55D, pyTop, (sz1 + rUpperOut - 0.15D) * 0.5D, 0.45D, 0.05D, 0.65D);
        railing(t, sx1 - 0.28D, pyTop, sz1, -0.35D, pyTop, rUpperOut - 0.08D, 0.88D, 1);
        railing(t, sx1 + 0.28D, pyTop, sz1, 0.35D, pyTop, rUpperOut - 0.08D, 0.88D, 1);

        t.draw();
    }

    // ------------------------------------------------------------ ОБЕРТОВА ЧАСТИНА (система u, v, w)

    /** Сіре: поворотний круг, нижня рама надбудови, опорні консолі машинного відділення та кабіни. */
    private static void buildRotGray() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // Поворотний круг-основа (піднятий вище кругових перил обічайки порталу!)
        octPrismY(t, 0.0D, 0.0D, 2.08D, 0.20D, 0.0D, 0.0D, 1.98D, 0.82D);

        // Поворотна рама на висоті v = +0.92 над PLAT (перила порталу на v = +0.80 вільно проходять під нею)
        LepGeo.boxTiled(t, -1.85D, 0.94D, 0.0D, 5.45D, 0.22D, 2.15D, 0.5D);

        // Консольні підкоси під машинним відділенням
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, -1.65D, 0.94D, c * 1.75D, -6.55D, 2.65D, c * 1.75D, 0.32D);
            LepGeo.beam(t, -3.95D, 0.94D, c * 1.75D, -3.95D, 2.65D, c * 1.75D, 0.26D);
        }
        // Палуба машинного відділення та задній відкритий балкон
        LepGeo.boxTiled(t, -4.35D, 2.75D, 0.0D, 3.05D, 0.18D, 2.35D, 0.5D);

        // Нижній підвісний баласт / короб під машинним відділенням
        LepGeo.boxTiled(t, -4.45D, 1.68D, 0.0D, 1.95D, 0.62D, 2.10D, 0.5D);

        // Виносна опорна ферма під кабіну машиніста (винесена збоку від шарніра стріли!)
        double cw = CAB_CW;
        double vFloor = CAB_V0 - 0.10D;
        LepGeo.boxTiled(t, (CAB_U0 + CAB_U1) * 0.5D - 0.35D, vFloor, cw, 1.55D, 0.10D, CAB_HW + 0.18D, 0.5D);
        LepGeo.beam(t, 0.85D, 0.95D, cw - 0.55D, CAB_U1 - 0.35D, vFloor, cw - 0.55D, 0.24D);
        LepGeo.beam(t, 0.85D, 0.95D, cw + 0.55D, CAB_U1 - 0.35D, vFloor, cw + 0.55D, 0.24D);
        LepGeo.beam(t, 0.45D, 2.20D, 1.05D, CAB_U0 + 0.35D, vFloor, cw - 0.45D, 0.20D);

        t.draw();
    }

    /** Фарбоване: висока башта колони та корпус машинного відділення. */
    private static void buildRotTint() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double top = PortCraneKin.C0V + 0.55D;
        // Основна висока конічна башта-колона над поворотною рамою
        octPrismY(t, 0.0D, 0.0D, 1.56D, 1.02D, -0.32D, 0.0D, 0.88D, top);

        // Нижній конус колони, що спускається крізь обічайку порталу на підп'ятник
        double bottomCone = -(PLAT - TileEntityPortCrane.KNEE_Y - 1.15D);
        octPrismY(t, 0.0D, 0.0D, 1.50D, 0.20D, 0.0D, 0.0D, 0.65D, bottomCone);

        // Масивний кузов машинного відділення
        LepGeo.boxTiled(t, -3.95D, 4.18D, 0.0D, 2.35D, 1.25D, 2.20D, 0.5D);
        LepGeo.boxTiled(t, -3.95D, 5.48D, 0.0D, 2.48D, 0.08D, 2.32D, 0.5D);
        LepGeo.boxTiled(t, -3.65D, 5.72D, 0.0D, 1.35D, 0.16D, 1.15D, 0.5D);

        // Головка колони під шарнір коромисла (C0)
        LepGeo.box(t, PortCraneKin.C0U, PortCraneKin.C0V, 0.0D, 0.98D, 0.72D, 1.14D);
        LepGeo.box(t, PortCraneKin.C0U + 0.42D, PortCraneKin.C0V - 0.65D, 0.0D, 0.65D, 0.30D, 0.98D);

        // Кронштейни нижнього шарніра стріли (B0) — не заходять у кабіну (w0 кабіни = 1.20D)
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, PortCraneKin.B0U - 0.25D, PortCraneKin.B0V, c * 0.92D, 0.85D, 0.56D, 0.16D);
        }

        // Кронштейн кріплення механізму зміни вильоту (L0) на середній частині башти
        LepGeo.box(t, PortCraneKin.L0U - 0.28D, PortCraneKin.L0V, 0.0D, 0.65D, 0.45D, 0.66D);

        t.draw();
    }

    /** Темне: ярусні галереї з прорізами для драбини, шарніри, вікна й перила. */
    private static void buildRotDark() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // Палець шарніра B0 закінчується на ±1.12D (до стінки кабіни на 1.20D залишається чистий простір)
        cylinderW(t, PortCraneKin.B0U, PortCraneKin.B0V, -1.12D, 1.12D, 0.18D, 10);
        cylinderW(t, PortCraneKin.C0U, PortCraneKin.C0V, -1.28D, 1.28D, 0.21D, 10);
        cylinderW(t, PortCraneKin.L0U, PortCraneKin.L0V, -0.74D, 0.74D, 0.17D, 10);
        cylinderW(t, PortCraneKin.C0U + 0.65D, PortCraneKin.C0V + 0.62D, -0.40D, 0.40D, 0.38D, 12);

        // Вертикальна службова драбина зовні башти (з боку -W, по зовнішньому контуру балконів)
        double ladU = -0.15D;
        double ladW = -1.62D;
        LepGeo.beam(t, ladU - 0.24D, 2.95D, ladW, ladU - 0.24D, 14.35D, ladW, 0.045D);
        LepGeo.beam(t, ladU + 0.24D, 2.95D, ladW, ladU + 0.24D, 14.35D, ladW, 0.045D);
        int towerRungs = 33;
        for (int i = 1; i < towerRungs; i++) {
            double lv = 2.95D + (14.35D - 2.95D) * i / towerRungs;
            LepGeo.beam(t, ladU - 0.24D, lv, ladW, ladU + 0.24D, lv, ladW, 0.032D);
        }

        // Ярусні обхідні галереї навколо башти з логічним проходом до драбини на кожному ярусі
        double[] tierV = { 6.65D, 9.15D, 11.75D, 14.15D };
        for (int i = 0; i < tierV.length; i++) {
            double tv = tierV[i];
            double cu = -0.15D;
            double ru = 1.50D - i * 0.10D;
            double rw = 1.48D - i * 0.06D;
            // Настил галереї
            LepGeo.box(t, cu, tv, 0.0D, ru, 0.05D, rw);
            // Перехідний місток від краю галереї до драбини на ladW = -1.62D
            LepGeo.box(t, ladU, tv, -1.52D, 0.34D, 0.05D, 0.14D);

            // Перила по периметру з розривом навпроти драбини (від ladU - 0.34 до ladU + 0.34 на боці -rw)
            railing(t, cu - ru, tv + 0.05D, rw, cu + ru, tv + 0.05D, rw, 0.78D, 2);
            railing(t, cu - ru, tv + 0.05D, -rw, cu - ru, tv + 0.05D, rw, 0.78D, 2);
            railing(t, cu + ru, tv + 0.05D, -rw, cu + ru, tv + 0.05D, rw, 0.78D, 2);

            railing(t, cu - ru, tv + 0.05D, -rw, ladU - 0.34D, tv + 0.05D, -rw, 0.78D, 1);
            railing(t, ladU + 0.34D, tv + 0.05D, -rw, cu + ru, tv + 0.05D, -rw, 0.78D, 1);
            // Бічні поручні входу до драбини
            railing(t, ladU - 0.34D, tv + 0.05D, -rw, ladU - 0.34D, tv + 0.05D, ladW, 0.78D, 1);
            railing(t, ladU + 0.34D, tv + 0.05D, -rw, ladU + 0.34D, tv + 0.05D, ladW, 0.78D, 1);
        }

        // Вікна, фірмові таблички та двері машинного відділення
        for (int c = -1; c <= 1; c += 2) {
            double wz = c * 2.21D;
            LepGeo.box(t, -2.75D, 4.35D, wz, 0.52D, 0.48D, 0.02D);
            LepGeo.box(t, -4.85D, 4.35D, wz, 0.52D, 0.48D, 0.02D);
            LepGeo.box(t, -3.80D, 3.85D, wz, 0.85D, 0.22D, 0.03D);
        }
        LepGeo.box(t, -6.31D, 4.00D, 0.0D, 0.02D, 0.92D, 0.48D);

        // Огородження заднього балкона та даху машинного відділення
        double deckY = 2.93D;
        railing(t, -7.35D, deckY, -2.28D, -7.35D, deckY, 2.28D, 0.95D, 4);
        railing(t, -7.35D, deckY, -2.28D, -1.35D, deckY, -2.28D, 0.95D, 5);
        railing(t, -7.35D, deckY, 2.28D, -1.35D, deckY, 2.28D, 0.95D, 5);

        double roofY = 5.56D;
        railing(t, -6.35D, roofY, -2.22D, -1.55D, roofY, -2.22D, 0.85D, 4);
        railing(t, -6.35D, roofY, 2.22D, -1.55D, roofY, 2.22D, 0.85D, 4);
        railing(t, -6.35D, roofY, -2.22D, -6.35D, roofY, 2.22D, 0.85D, 4);

        t.draw();
    }

    // ------------------------------------------------------------ СТРІЛОВА СИСТЕМА (кешується за кутом theta)

    private static void buildBoomTint(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu = s[PortCraneKin.TU], tv = s[PortCraneKin.TV];

        // 1. СТРІЛА: дві безшовні коробчаті балки зі змінним перерізом
        for (int c = -1; c <= 1; c += 2) {
            seamlessTaperBeam(t, PortCraneKin.B0U, PortCraneKin.B0V, j1u, j1v, c * 0.62D, 0.44D, 0.72D, 1.12D, 0.80D);
        }
        for (int i = 1; i < 6; i++) {
            double f = i / 6.0D;
            double pu = PortCraneKin.B0U + (j1u - PortCraneKin.B0U) * f;
            double pv = PortCraneKin.B0V + (j1v - PortCraneKin.B0V) * f;
            LepGeo.beam(t, pu, pv, -0.62D, pu, pv, 0.62D, 0.36D);
        }

        // Верхня технологічна площадка обслуговування головного шарніра J1 (без зайвої «платформи в нікуди» посеред стріли)
        LepGeo.box(t, j1u - 0.15D, j1v - 0.42D, 0.0D, 0.72D, 0.06D, 1.15D);

        // 2. ХОБОТ / ГУСЬОК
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

        // 3. ВЕРХНЄ КОРОМИСЛО / ОТТЯЖКА з трапом
        walkwayBeam(t, PortCraneKin.C0U, PortCraneKin.C0V, j2u, j2v, 0.64D, 0.65D);

        // 4. ХВІСТ КОРОМИСЛА ТА ПРОТИВАГА
        double[] k = PortCraneKin.tailEnd(s);
        walkwayBeam(t, PortCraneKin.C0U, PortCraneKin.C0V, k[0], k[1], 0.64D, 0.62D);
        LepGeo.beam(t, k[0], k[1], -0.85D, k[0], k[1], 0.85D, 0.42D);
        cylinderW(t, k[0], k[1] - 0.18D, -1.45D, 1.45D, 1.12D, 16);
        LepGeo.box(t, k[0] - 0.35D, k[1] - 0.18D, 0.0D, 0.55D, 1.05D, 1.46D);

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

        // Перила верхньої площадки обслуговування шарніра J1
        double topPv = j1v - 0.36D;
        railing(t, j1u - 0.82D, topPv, -1.10D, j1u + 0.52D, topPv, -1.10D, 0.82D, 2);
        railing(t, j1u - 0.82D, topPv, 1.10D, j1u + 0.52D, topPv, 1.10D, 0.82D, 2);
        railing(t, j1u + 0.52D, topPv, -1.10D, j1u + 0.52D, topPv, 1.10D, 0.82D, 2);

        // Механізм зміни вильоту (телескопічна рейка/гвинт)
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

        // Високі перила вздовж усього коромисла
        double[] k = PortCraneKin.tailEnd(s);
        double offV = 0.36D;
        railing(t, PortCraneKin.C0U, PortCraneKin.C0V + offV, -0.66D, j2u, j2v + offV, -0.66D, 0.82D, 8);
        railing(t, PortCraneKin.C0U, PortCraneKin.C0V + offV, 0.66D, j2u, j2v + offV, 0.66D, 0.82D, 8);
        railing(t, k[0], k[1] + offV, -0.66D, PortCraneKin.C0U, PortCraneKin.C0V + offV, -0.66D, 0.82D, 4);
        railing(t, k[0], k[1] + offV, 0.66D, PortCraneKin.C0U, PortCraneKin.C0V + offV, 0.66D, 0.82D, 4);

        t.draw();
    }

    // ------------------------------------------------------------ КАБІНА ОПЕРАТОРА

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
            LepGeo.box(t, (uBack + uBotFront) * 0.5D - 0.15D, catY, cw - 0.10D, 1.55D, 0.04D, CAB_HW + 0.42D);
            railing(t, uBack - 0.15D, catY, w0 - 0.04D, uBotFront + 0.15D, catY, w0 - 0.04D, 0.78D, 3);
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