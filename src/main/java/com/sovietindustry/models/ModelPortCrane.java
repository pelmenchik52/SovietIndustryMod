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

@SideOnly(Side.CLIENT)
public class ModelPortCrane {

    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK  =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation TEX_CABIN =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");

    private static final float GR = 0.54F, GG = 0.59F, GB = 0.63F;

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double PLAT     = PortCraneKin.PLAT;

    private static final double Y_FOOT     = TileEntityPortCrane.LEG_BASE_Y;
    private static final double Y_KNEE     = 7.20D;
    private static final double Y_LOW_PLAT = 7.65D;
    private static final double Y_MID_RING = 10.45D;
    private static final double Y_TOP_DRUM = PLAT - 0.55D;

    private static final double CAB_U0 = 1.45D, CAB_U1 = 3.95D;
    private static final double CAB_V0 = TileEntityPortCrane.CAB_FLOOR_V;
    private static final double CAB_V1 = CAB_V0 + 2.45D;
    private static final double CAB_CW = TileEntityPortCrane.SEAT_W;
    private static final double CAB_HW = 0.85D;

    private final Map<Integer, Integer> portalLists = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> boomLists   = new HashMap<Integer, Integer>();
    private int rotBase = -1;

    public void render(int span, double phi, double theta,
                       double hy, float r, float g, float b, boolean cabOpen) {
        Minecraft mc = Minecraft.getMinecraft();

        Integer pid = portalLists.get(Integer.valueOf(span));
        if (pid == null) {
            int base = GLAllocation.generateDisplayLists(2);
            GL11.glNewList(base,     GL11.GL_COMPILE); buildPortalGray(span); GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE); buildPortalDark(span); GL11.glEndList();
            pid = Integer.valueOf(base);
            portalLists.put(Integer.valueOf(span), pid);
        }

        if (rotBase < 0) {
            rotBase = GLAllocation.generateDisplayLists(3);
            GL11.glNewList(rotBase,     GL11.GL_COMPILE); buildRotGray(); GL11.glEndList();
            GL11.glNewList(rotBase + 1, GL11.GL_COMPILE); buildRotTint(); GL11.glEndList();
            GL11.glNewList(rotBase + 2, GL11.GL_COMPILE); buildRotDark(); GL11.glEndList();
        }

        int tk = (int) Math.round(PortCraneKin.clampTheta(theta) * 2.0D);
        Integer bid = boomLists.get(Integer.valueOf(tk));
        if (bid == null) {
            double th = tk / 2.0D;
            int base = GLAllocation.generateDisplayLists(2);
            GL11.glNewList(base,     GL11.GL_COMPILE); buildBoomTint(th); GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE); buildBoomDark(th); GL11.glEndList();
            bid = Integer.valueOf(base);
            boomLists.put(Integer.valueOf(tk), bid);
        }

        double[] sol = PortCraneKin.solve(theta);

        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(pid.intValue());

        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, PLAT, 0.0D);
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);

        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(rotBase);

        GL11.glColor3f(r, g, b);
        GL11.glCallList(rotBase + 1);
        GL11.glCallList(bid.intValue());
        drawCab(cabOpen, false);

        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glCallList(rotBase + 2);
        GL11.glCallList(bid.intValue() + 1);
        drawCab(cabOpen, true);
        drawRopesAndHook(sol, hy);

        if (!cabOpen) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(0.78F, 0.92F, 1.0F, 0.42F);
            mc.renderEngine.bindTexture(TEX_CABIN);
            drawGlass();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glDisable(GL11.GL_BLEND);
        }
        GL11.glPopMatrix();

        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(pid.intValue() + 1);
    }

    // =========================================================================
    //  ГЕОМЕТРИЧНІ ПРИМІТИВИ
    // =========================================================================

    private static void frustum(Tessellator t,
                                double cx0, double cz0, double hx0, double hz0, double y0,
                                double cx1, double cz1, double hx1, double hz1, double y1) {
        double[][] bot = {
            { cx0 - hx0, cz0 - hz0 }, { cx0 + hx0, cz0 - hz0 },
            { cx0 + hx0, cz0 + hz0 }, { cx0 - hx0, cz0 + hz0 }
        };
        double[][] top = {
            { cx1 - hx1, cz1 - hz1 }, { cx1 + hx1, cz1 - hz1 },
            { cx1 + hx1, cz1 + hz1 }, { cx1 - hx1, cz1 + hz1 }
        };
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

    private static void orientedTaperStrut(Tessellator t,
                                           double x1, double y1, double z1,
                                           double x2, double y2, double z2,
                                           double hw1, double hd1,
                                           double hw2, double hd2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-6D) return;
        double ax = dx / len, ay = dy / len, az = dz / len;

        double ux = -az, uy = 0.0D, uz = ax;
        double ul = Math.sqrt(ux * ux + uz * uz);
        if (ul < 1.0E-5D) {
            ux = 1.0D; uz = 0.0D;
        } else {
            ux /= ul; uz /= ul;
        }
        double vx = ay * uz - az * uy;
        double vy = az * ux - ax * uz;
        double vz = ax * uy - ay * ux;

        double[][] cs = { { 1, 1 }, { -1, 1 }, { -1, -1 }, { 1, -1 } };
        double[][] nr = { { vx, vy, vz }, { -ux, -uy, -uz }, { -vx, -vy, -vz }, { ux, uy, uz } };
        double[][] p1 = new double[4][3];
        double[][] p2 = new double[4][3];
        for (int k = 0; k < 4; k++) {
            p1[k][0] = x1 + ux * cs[k][0] * hw1 + vx * cs[k][1] * hd1;
            p1[k][1] = y1 + uy * cs[k][0] * hw1 + vy * cs[k][1] * hd1;
            p1[k][2] = z1 + uz * cs[k][0] * hw1 + vz * cs[k][1] * hd1;

            p2[k][0] = x2 + ux * cs[k][0] * hw2 + vx * cs[k][1] * hd2;
            p2[k][1] = y2 + uy * cs[k][0] * hw2 + vy * cs[k][1] * hd2;
            p2[k][2] = z2 + uz * cs[k][0] * hw2 + vz * cs[k][1] * hd2;
        }

        double tv = Math.max(0.5D, len * 0.6D);
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) & 3;
            t.setNormal((float) nr[k][0], (float) nr[k][1], (float) nr[k][2]);
            t.addVertexWithUV(p1[k][0], p1[k][1], p1[k][2], 0.0D, 0.0D);
            t.addVertexWithUV(p2[k][0], p2[k][1], p2[k][2], 0.0D, tv);
            t.addVertexWithUV(p2[n][0], p2[n][1], p2[n][2], 1.0D, tv);
            t.addVertexWithUV(p1[n][0], p1[n][1], p1[n][2], 1.0D, 0.0D);
        }
        t.setNormal((float) ax, (float) ay, (float) az);
        for (int k = 0; k < 4; k++) {
            t.addVertexWithUV(p2[k][0], p2[k][1], p2[k][2], cs[k][0] > 0 ? 1 : 0, cs[k][1] > 0 ? 1 : 0);
        }
        t.setNormal((float) -ax, (float) -ay, (float) -az);
        for (int k = 3; k >= 0; k--) {
            t.addVertexWithUV(p1[k][0], p1[k][1], p1[k][2], cs[k][0] > 0 ? 1 : 0, cs[k][1] > 0 ? 1 : 0);
        }
    }

    private static void polyPrismY(Tessellator t,
                                   double cx0, double cz0, double r0, double y0,
                                   double cx1, double cz1, double r1, double y1, int sides) {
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
            t.addVertexWithUV(cx1 + Math.cos(a2) * r1, y1, cz1 + Math.sin(a2) * r1, 1.0, 0.5);
        }
        t.setNormal(0, -1, 0);
        for (int i = 0; i < sides; i += 2) {
            double a0 = 2.0D * Math.PI * i / sides;
            double a1 = 2.0D * Math.PI * (i + 1) / sides;
            double a2 = 2.0D * Math.PI * (i + 2) / sides;
            t.addVertexWithUV(cx0, y0, cz0, 0.5, 0.5);
            t.addVertexWithUV(cx0 + Math.cos(a2) * r0, y0, cz0 + Math.sin(a2) * r0, 1.0, 0.5);
            t.addVertexWithUV(cx0 + Math.cos(a1) * r0, y0, cz0 + Math.sin(a1) * r0, 0.8, 0.9);
            t.addVertexWithUV(cx0 + Math.cos(a0) * r0, y0, cz0 + Math.sin(a0) * r0, 0.5, 1);
        }
    }

    private static void ringY(Tessellator t, double rOut, double rIn, double y0, double y1, int sides) {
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
            t.addVertexWithUV(c1 * rIn,  y1, s1 * rIn,  1, 1);
            t.addVertexWithUV(c0 * rIn,  y1, s0 * rIn,  0, 1);

            t.setNormal(0, -1, 0);
            t.addVertexWithUV(c0 * rIn,  y0, s0 * rIn,  0, 0);
            t.addVertexWithUV(c1 * rIn,  y0, s1 * rIn,  1, 0);
            t.addVertexWithUV(c1 * rOut, y0, s1 * rOut, 1, 1);
            t.addVertexWithUV(c0 * rOut, y0, s0 * rOut, 0, 1);
        }
    }

    private static void prismW(Tessellator t, double cu, double cv, double w0, double w1,
                               double radius, int sides, double angleOffsetRad) {
        for (int i = 0; i < sides; i++) {
            double a0 = angleOffsetRad + 2.0D * Math.PI * i / sides;
            double a1 = angleOffsetRad + 2.0D * Math.PI * (i + 1) / sides;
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
            t.setNormal(0, 0, s == 0 ? -1.0F : 1.0F);
            for (int i = 0; i < sides; i += 2) {
                double a0 = angleOffsetRad + 2.0D * Math.PI * i / sides;
                double a1 = angleOffsetRad + 2.0D * Math.PI * (i + 1) / sides;
                double a2 = angleOffsetRad + 2.0D * Math.PI * (i + 2) / sides;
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

    private static void cylinderW(Tessellator t, double cu, double cv, double w0, double w1, double r, int sides) {
        prismW(t, cu, cv, w0, w1, r, sides, 0.0D);
    }

    private static void railing(Tessellator t,
                                double x1, double y1, double z1,
                                double x2, double y2, double z2,
                                double height, int posts) {
        LepGeo.beam(t, x1, y1 + height,         z1, x2, y2 + height,         z2, 0.050D);
        LepGeo.beam(t, x1, y1 + height * 0.52D, z1, x2, y2 + height * 0.52D, z2, 0.036D);
        int n = Math.max(1, posts);
        for (int i = 0; i <= n; i++) {
            double f  = (double) i / n;
            double px = x1 + (x2 - x1) * f;
            double py = y1 + (y2 - y1) * f;
            double pz = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, px, py + height, pz, 0.044D);
        }
    }

    private static void circularRailing(Tessellator t, double r, double y, double height,
                                        double startDeg, double endDeg, int segs) {
        double a0 = Math.toRadians(startDeg);
        double a1 = Math.toRadians(endDeg);
        for (int i = 0; i < segs; i++) {
            double t0 = a0 + (a1 - a0) * i / segs;
            double t1 = a0 + (a1 - a0) * (i + 1) / segs;
            double x0 = Math.cos(t0) * r, z0 = Math.sin(t0) * r;
            double x1 = Math.cos(t1) * r, z1 = Math.sin(t1) * r;
            LepGeo.beam(t, x0, y + height,         z0, x1, y + height,         z1, 0.048D);
            LepGeo.beam(t, x0, y + height * 0.52D, z0, x1, y + height * 0.52D, z1, 0.035D);
            LepGeo.beam(t, x0, y,                  z0, x0, y + height,         z0, 0.042D);
        }
        double xe = Math.cos(a1) * r, ze = Math.sin(a1) * r;
        LepGeo.beam(t, xe, y, ze, xe, y + height, ze, 0.042D);
    }

    private static void stairFlight(Tessellator t,
                                    double x0, double y0, double z0,
                                    double x1, double y1, double z1,
                                    double halfW, double railH, int steps) {
        double dx = x1 - x0, dz = z1 - z0;
        double hLen = Math.sqrt(dx * dx + dz * dz);
        double sx, sz;
        if (hLen < 1.0E-5D) {
            sx = 1.0D; sz = 0.0D;
        } else {
            sx = -dz / hLen; sz = dx / hLen;
        }
        double lx0 = x0 + sx * halfW, lz0 = z0 + sz * halfW;
        double rx0 = x0 - sx * halfW, rz0 = z0 - sz * halfW;
        double lx1 = x1 + sx * halfW, lz1 = z1 + sz * halfW;
        double rx1 = x1 - sx * halfW, rz1 = z1 - sz * halfW;

        LepGeo.beam(t, lx0, y0, lz0, lx1, y1, lz1, 0.068D);
        LepGeo.beam(t, rx0, y0, rz0, rx1, y1, rz1, 0.068D);

        int posts = Math.max(2, steps / 4);
        railing(t, lx0, y0, lz0, lx1, y1, lz1, railH, posts);
        railing(t, rx0, y0, rz0, rx1, y1, rz1, railH, posts);

        for (int i = 1; i < steps; i++) {
            double f  = (double) i / steps;
            double px = x0 + (x1 - x0) * f;
            double py = y0 + (y1 - y0) * f;
            double pz = z0 + (z1 - z0) * f;
            LepGeo.beam(t, px + sx * (halfW - 0.03D), py, pz + sz * (halfW - 0.03D),
                           px - sx * (halfW - 0.03D), py, pz - sz * (halfW - 0.03D), 0.065D);
        }
    }

    private static void cagedVerticalLadder(Tessellator t,
                                            double u, double w,
                                            double vBot, double vTop,
                                            double halfW,
                                            double outU, double outW,
                                            double cageStartV, double hoopR) {
        double sideU = -outW, sideW = outU;

        LepGeo.beam(t, u + sideU * halfW, vBot, w + sideW * halfW,
                       u + sideU * halfW, vTop + 0.88D, w + sideW * halfW, 0.045D);
        LepGeo.beam(t, u - sideU * halfW, vBot, w - sideW * halfW,
                       u - sideU * halfW, vTop + 0.88D, w - sideW * halfW, 0.045D);

        int rungs = Math.max(4, (int) Math.round((vTop - vBot) / 0.33D));
        for (int i = 1; i <= rungs; i++) {
            double rv = vBot + (vTop - vBot) * i / rungs;
            LepGeo.beam(t, u + sideU * halfW, rv, w + sideW * halfW,
                           u - sideU * halfW, rv, w - sideW * halfW, 0.032D);
        }

        final int SEGS = 10;
        for (double hv = cageStartV; hv <= vTop - 0.15D; hv += 0.80D) {
            for (int i = 0; i < SEGS; i++) {
                double a0 = -0.5D * Math.PI + Math.PI * i / SEGS;
                double a1 = -0.5D * Math.PI + Math.PI * (i + 1) / SEGS;
                double c0 = Math.cos(a0), s0 = Math.sin(a0);
                double c1 = Math.cos(a1), s1 = Math.sin(a1);
                double p0u = u + outU * c0 * hoopR + sideU * s0 * hoopR;
                double p0w = w + outW * c0 * hoopR + sideW * s0 * hoopR;
                double p1u = u + outU * c1 * hoopR + sideU * s1 * hoopR;
                double p1w = w + outW * c1 * hoopR + sideW * s1 * hoopR;
                LepGeo.beam(t, p0u, hv, p0w, p1u, hv, p1w, 0.026D);
            }
        }
        double cageEndV = vTop - 0.15D;
        if (cageEndV > cageStartV + 0.2D) {
            double[] angs = { -Math.PI * 0.34D, 0.0D, Math.PI * 0.34D };
            for (double a : angs) {
                double cu = u + outU * Math.cos(a) * hoopR + sideU * Math.sin(a) * hoopR;
                double cw = w + outW * Math.cos(a) * hoopR + sideW * Math.sin(a) * hoopR;
                LepGeo.beam(t, cu, cageStartV, cw, cu, cageEndV, cw, 0.024D);
            }
        }
    }

    private static void angledCagedLadder(Tessellator t,
                                          double u0, double v0,
                                          double u1, double v1,
                                          double halfW, double hoopR, int hoops) {
        double du = u1 - u0, dv = v1 - v0;
        double len = Math.sqrt(du * du + dv * dv);
        if (len < 0.2D) return;
        double ax = du / len, av = dv / len;
        double nu = -av, nv = ax;
        if (nv < 0) { nu = -nu; nv = -nv; }

        LepGeo.beam(t, u0, v0, -halfW, u1, v1, -halfW, 0.042D);
        LepGeo.beam(t, u0, v0,  halfW, u1, v1,  halfW, 0.042D);

        int rungs = Math.max(6, (int) Math.round(len / 0.48D));
        for (int i = 1; i < rungs; i++) {
            double f = (double) i / rungs;
            double ru = u0 + du * f, rv = v0 + dv * f;
            LepGeo.beam(t, ru, rv, -halfW, ru, rv, halfW, 0.030D);
        }

        final int SEGS = 8;
        for (int h = 1; h < hoops; h++) {
            double f = (double) h / hoops;
            double cu = u0 + du * f, cv = v0 + dv * f;
            for (int i = 0; i < SEGS; i++) {
                double a0 = Math.PI * i / SEGS;
                double a1 = Math.PI * (i + 1) / SEGS;
                double h0 = Math.sin(a0) * hoopR, w0 = -Math.cos(a0) * halfW * 1.35D;
                double h1 = Math.sin(a1) * hoopR, w1 = -Math.cos(a1) * halfW * 1.35D;
                LepGeo.beam(t, cu + nu * h0, cv + nv * h0, w0,
                               cu + nu * h1, cv + nv * h1, w1, 0.025D);
            }
        }
        double f0 = 1.0D / hoops, f1 = (hoops - 1.0D) / hoops;
        double su0 = u0 + du * f0, sv0 = v0 + dv * f0;
        double su1 = u0 + du * f1, sv1 = v0 + dv * f1;
        LepGeo.beam(t, su0 + nu * hoopR, sv0 + nv * hoopR, 0.0D,
                       su1 + nu * hoopR, sv1 + nv * hoopR, 0.0D, 0.026D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, su0 + nu * (hoopR * 0.65D), sv0 + nv * (hoopR * 0.65D), c * halfW * 1.05D,
                           su1 + nu * (hoopR * 0.65D), sv1 + nv * (hoopR * 0.65D), c * halfW * 1.05D, 0.024D);
        }
    }

    private static void multiTaperBeam(Tessellator t,
                                       double u1, double v1, double u2, double v2,
                                       double wCenter,
                                       double[] frac, double[] halfW, double[] depth) {
        double len = Math.sqrt((u2 - u1) * (u2 - u1) + (v2 - v1) * (v2 - v1));
        if (len < 1.0E-6D) return;
        double du = (u2 - u1) / len, dv = (v2 - v1) / len;
        double nu = -dv, nv = du;

        for (int seg = 0; seg < frac.length - 1; seg++) {
            double f0  = frac[seg], f1 = frac[seg + 1];
            double h0  = depth[seg] * 0.5D, h1 = depth[seg + 1] * 0.5D;
            double hw0 = halfW[seg], hw1 = halfW[seg + 1];

            double au = u1 + (u2 - u1) * f0, av = v1 + (v2 - v1) * f0;
            double bu = u1 + (u2 - u1) * f1, bv = v1 + (v2 - v1) * f1;

            double aTopU = au + nu * h0, aTopV = av + nv * h0;
            double aBotU = au - nu * h0, aBotV = av - nv * h0;
            double bTopU = bu + nu * h1, bTopV = bv + nv * h1;
            double bBotU = bu - nu * h1, bBotV = bv - nv * h1;
            double uvL   = len * (f1 - f0) * 0.5D;

            t.setNormal((float) nu, (float) nv, 0.0F);
            t.addVertexWithUV(aTopU, aTopV, wCenter - hw0, 0,   0);
            t.addVertexWithUV(bTopU, bTopV, wCenter - hw1, uvL, 0);
            t.addVertexWithUV(bTopU, bTopV, wCenter + hw1, uvL, 1);
            t.addVertexWithUV(aTopU, aTopV, wCenter + hw0, 0,   1);

            t.setNormal((float) -nu, (float) -nv, 0.0F);
            t.addVertexWithUV(aBotU, aBotV, wCenter + hw0, 0,   0);
            t.addVertexWithUV(bBotU, bBotV, wCenter + hw1, uvL, 0);
            t.addVertexWithUV(bBotU, bBotV, wCenter - hw1, uvL, 1);
            t.addVertexWithUV(aBotU, aBotV, wCenter - hw0, 0,   1);

            t.setNormal(0.0F, 0.0F, -1.0F);
            t.addVertexWithUV(aBotU, aBotV, wCenter - hw0, 0,   1);
            t.addVertexWithUV(bBotU, bBotV, wCenter - hw1, uvL, 1);
            t.addVertexWithUV(bTopU, bTopV, wCenter - hw1, uvL, 0);
            t.addVertexWithUV(aTopU, aTopV, wCenter - hw0, 0,   0);

            t.setNormal(0.0F, 0.0F, 1.0F);
            t.addVertexWithUV(aTopU, aTopV, wCenter + hw0, 0,   0);
            t.addVertexWithUV(bTopU, bTopV, wCenter + hw1, uvL, 0);
            t.addVertexWithUV(bBotU, bBotV, wCenter + hw1, uvL, 1);
            t.addVertexWithUV(aBotU, aBotV, wCenter + hw0, 0,   1);
        }
    }

    // =========================================================================
    //  ПОРТАЛ (нерухома основа: 4 ноги, 2 круглі секції, механізм, сходи)
    // =========================================================================

    private static void buildPortalGray(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double gauge = span * 0.5D;
        double xFoot = TileEntityPortCrane.FOOT_X;
        double zFoot = gauge;
        double xKnee = 3.90D;
        double zKnee = gauge + 0.45D;

        double rTopRingOut = 2.45D;
        double rTopRingIn  = 1.60D;
        double diagTopR    = 1.62D;

        // 1. Чотири ноги порталу
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.boxTiled(t, sx * xFoot, Y_FOOT + 0.12D, sz * zFoot, 0.92D, 0.14D, 0.74D, 0.5D);

                frustum(t, sx * xFoot, sz * zFoot, 0.80D, 0.64D, Y_FOOT + 0.25D,
                           sx * xKnee, sz * zKnee, 0.72D, 0.64D, Y_KNEE);

                orientedTaperStrut(t,
                    sx * xKnee, Y_KNEE + 0.15D, sz * zKnee,
                    sx * diagTopR, Y_TOP_DRUM, sz * diagTopR,
                    0.50D, 0.52D,
                    0.34D, 0.36D);

                LepGeo.beam(t, sx * xKnee, Y_KNEE - 1.55D, sz * zKnee,
                               sx * (xKnee - 1.35D), Y_KNEE - 0.15D, sz * zKnee, 0.34D);
                LepGeo.beam(t, sx * xKnee, Y_KNEE - 1.55D, sz * zKnee,
                               sx * xKnee, Y_KNEE - 0.15D, sz * (zKnee - 1.35D), 0.34D);
            }
            LepGeo.boxTiled(t, sx * xKnee, Y_KNEE, 0.0D, 0.64D, 0.48D, zKnee - 0.10D, 0.5D);
        }

        for (int sz = -1; sz <= 1; sz += 2) {
            LepGeo.boxTiled(t, 0.0D, Y_KNEE, sz * zKnee, xKnee - 0.10D, 0.48D, 0.58D, 0.5D);
        }

        // 2. Хрестовина у рівні коліна + нижня кругла платформа (Y_LOW_PLAT = 7.65)
        LepGeo.boxTiled(t, 0.0D, Y_KNEE, 0.0D, xKnee, 0.44D, 0.78D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, Y_KNEE, 0.0D, 0.78D, 0.44D, zKnee, 0.5D);
        ringY(t, 2.65D, 0.85D, Y_LOW_PLAT - 0.16D, Y_LOW_PLAT, 24);

        // ВИПРАВЛЕНО: Винесений вхідний балкон на Y_LOW_PLAT (x = 1.95, z = 2.95)
        // Сходи приходять на цей балкон збоку, повністю оминаючи поздовжній ригель коліна!
        LepGeo.boxTiled(t, 1.95D, Y_LOW_PLAT - 0.08D, 2.75D, 0.58D, 0.08D, 0.65D, 0.5D);

        // 3. Перша (менша) кругла секція (Y_MID_RING = 10.45) + винесена перехідна площадка
        ringY(t, 2.15D, 1.25D, Y_MID_RING - 0.24D, Y_MID_RING, 24);
        // Винесена площадка-місток на -X/-Z для прямого акуратного маршу сходів без зачіпання балок
        LepGeo.boxTiled(t, -2.35D, Y_MID_RING - 0.12D, 0.0D, 0.48D, 0.12D, 1.05D, 0.5D);

        double midFrac = (Y_MID_RING - 0.12D - (Y_KNEE + 0.15D)) / (Y_TOP_DRUM - (Y_KNEE + 0.15D));
        double legMidX = xKnee + (diagTopR - xKnee) * midFrac;
        double legMidZ = zKnee + (diagTopR - zKnee) * midFrac;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double ang = Math.atan2(sz * legMidZ, sx * legMidX);
                LepGeo.beam(t, Math.cos(ang) * 1.95D, Y_MID_RING - 0.12D, Math.sin(ang) * 1.95D,
                               sx * legMidX, Y_MID_RING - 0.12D, sz * legMidZ, 0.34D);
            }
        }

        // 4. Друга (верхня) кругла секція — опорний барабан ОПК + чиста галерея БЕЗ перил біля місця повороту
        ringY(t, rTopRingOut, rTopRingIn, PLAT - 0.88D, PLAT - 0.04D, 24);
        ringY(t, 3.05D, rTopRingOut - 0.05D, PLAT - 0.16D, PLAT - 0.04D, 24);

        t.draw();
    }

    private static void buildPortalDark(int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double gauge = span * 0.5D;
        double xFoot = TileEntityPortCrane.FOOT_X;
        double xKnee = 3.90D;
        double zKnee = gauge + 0.45D;

        // 1. Балансирні ходові візки та стяжка
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double x = sx * xFoot, z = sz * gauge;
                LepGeo.box(t, x, RAIL_TOP + 0.52D, z, 1.24D, 0.16D, 0.42D);
                for (int b = -1; b <= 1; b += 2) {
                    double bx = x + b * 0.82D;
                    LepGeo.box(t, bx, RAIL_TOP + 0.30D, z, 0.62D, 0.10D, 0.36D);
                    for (int w = -1; w <= 1; w += 2) {
                        double wx = bx + w * 0.35D;
                        cylinderW(t, wx, RAIL_TOP + 0.19D, z - 0.14D, z + 0.14D, 0.19D, 12);
                        cylinderW(t, wx, RAIL_TOP + 0.19D, z - 0.18D, z - 0.13D, 0.23D, 12);
                        cylinderW(t, wx, RAIL_TOP + 0.19D, z + 0.13D, z + 0.18D, 0.23D, 12);
                    }
                    LepGeo.box(t, bx + b * 0.70D, RAIL_TOP + 0.28D, z, 0.08D, 0.14D, 0.34D);
                }
            }
        }
        for (int sz = -1; sz <= 1; sz += 2) {
            LepGeo.beam(t, -xFoot + 1.2D, RAIL_TOP + 0.52D, sz * gauge,
                            xFoot - 1.2D, RAIL_TOP + 0.52D, sz * gauge, 0.14D);
        }

        // 2. Поворотний механізм всередині круглих секцій
        polyPrismY(t, 0.0D, 0.0D, 1.10D, Y_LOW_PLAT, 0.0D, 0.0D, 0.88D, Y_LOW_PLAT + 0.75D, 16);
        polyPrismY(t, 1.48D, 0.32D, 0.36D, Y_LOW_PLAT + 0.10D, 1.48D, 0.32D, 0.30D, Y_MID_RING + 0.85D, 12);
        LepGeo.beam(t, 0.85D, Y_MID_RING - 0.10D, 0.20D, 1.48D, Y_MID_RING - 0.10D, 0.32D, 0.24D);
        LepGeo.beam(t, 0.85D, Y_LOW_PLAT + 0.45D, 0.20D, 1.48D, Y_LOW_PLAT + 0.45D, 0.32D, 0.22D);
        ringY(t, 1.98D, 1.62D, PLAT - 0.06D, PLAT + 0.16D, 24);

        // Кабельна шахта-короб на +X нозі (без незрозумілого великого колеса)
        LepGeo.box(t, xKnee + 0.15D, 4.10D, zKnee * 0.85D, 0.38D, 0.55D, 0.30D);

        // 3. Перила площадок порталу (на верхній галереї біля місця повороту перила ПРИБРАНО!)
        // Нижня платформа (Y_LOW_PLAT, r=2.60): відкритий прохід до винесеного балкона (42°..68°) і на 1-й круг (166°..194°)
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D, -35.0D, 42.0D, 7);
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D,  68.0D, 166.0D, 9);
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D, 194.0D, 325.0D, 12);
        // Перила винесеного вхідного балкона на Y_LOW_PLAT
        railing(t, 1.37D, Y_LOW_PLAT, 2.25D, 1.37D, Y_LOW_PLAT, 3.40D, 0.85D, 1);
        railing(t, 2.53D, Y_LOW_PLAT, 2.25D, 2.53D, Y_LOW_PLAT, 3.40D, 0.85D, 1);

        // Перший менший круг (Y_MID_RING, r=2.10): відкритий прохід на -X винесену площадку (155°..205°)
        circularRailing(t, 2.10D, Y_MID_RING, 0.85D, -155.0D, 155.0D, 22);
        // Перила винесеного містка на Y_MID_RING (залишаємо відкритими торці під марші сходів)
        railing(t, -2.83D, Y_MID_RING, -1.05D, -2.83D, Y_MID_RING, 1.05D, 0.85D, 2);

        // 4. АКУРАТНІ ПРЯМІ СХОДИ ПОРТАЛУ (без впирання в балку та без проходження крізь текстури)
        // Марш 1: Земля біля колії → винесений вхідний балкон нижньої платформи (оминає ригель коліна!)
        double gLandX = 1.95D, gLandY = 0.95D, gLandZ = gauge + 1.45D;
        LepGeo.box(t, gLandX, gLandY - 0.04D, gLandZ + 0.15D, 0.55D, 0.05D, 0.45D);
        stairFlight(t, gLandX, RAIL_TOP + 0.06D, gLandZ + 0.95D,
                       gLandX, gLandY, gLandZ + 0.10D, 0.42D, 0.82D, 3);
        stairFlight(t, gLandX, gLandY, gLandZ, 1.95D, Y_LOW_PLAT, 3.35D, 0.42D, 0.84D, 14);

        // Марш 2: Прямий ортогональний марш вздовж X від Y_LOW_PLAT (-2.55, 0.65) на місток першого круга (-2.45, 0.65)
        // Піднімається вертикально/круто в чистому просторі між лівими ногами
        stairFlight(t, -2.55D, Y_LOW_PLAT, 0.72D, -2.45D, Y_MID_RING, -0.72D, 0.36D, 0.82D, 8);

        // Марш 3: Прямий марш від містка першого круга (-2.45, -0.72) на верхню площадку під ОПК (0.0, -2.65)
        stairFlight(t, -2.10D, Y_MID_RING, -0.85D, -0.45D, PLAT - 0.04D, -2.65D, 0.36D, 0.82D, 8);

        t.draw();
    }

    // =========================================================================
    //  ОБЕРТОВА НАДБУДОВА: ПРЯМОКУТНА ОСНОВА + БАШТА + ГЛУХА БУДКА + КАБІНА
    // =========================================================================

    private static void buildRotGray() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        for (int c = -1; c <= 1; c += 2) {
            LepGeo.boxTiled(t, -1.45D, 0.56D, c * 1.50D, 3.65D, 0.34D, 0.28D, 0.5D);
        }
        LepGeo.boxTiled(t, -4.85D, 0.56D, 0.0D, 0.28D, 0.34D, 1.78D, 0.5D);
        LepGeo.boxTiled(t, -1.65D, 0.56D, 0.0D, 0.32D, 0.34D, 1.78D, 0.5D);
        LepGeo.boxTiled(t,  0.00D, 0.56D, 0.0D, 0.36D, 0.34D, 1.78D, 0.5D);
        LepGeo.boxTiled(t,  1.95D, 0.56D, 0.0D, 0.28D, 0.34D, 1.78D, 0.5D);

        // Суцільний прямокутний палубний настил основи крана
        LepGeo.boxTiled(t, -0.08D, 0.92D, 0.0D, 2.28D, 0.07D, 2.00D, 0.5D);

        // Допоміжна вхідна площадка на +w краю поворотного столу для зручного виходу з порталу
        LepGeo.boxTiled(t, -1.75D, 0.92D, 2.32D, 0.62D, 0.07D, 0.42D, 0.5D);

        // Несучі похилі підкоси та баластна підлога задньої будки
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, -1.65D, 0.85D, c * 1.65D, -6.30D, 2.68D, c * 1.65D, 0.30D);
            LepGeo.beam(t, -3.85D, 0.85D, c * 1.65D, -3.85D, 2.68D, c * 1.65D, 0.24D);
        }
        LepGeo.boxTiled(t, -4.05D, 2.76D, 0.0D, 2.55D, 0.14D, 2.35D, 0.5D);
        LepGeo.boxTiled(t, -4.35D, 1.82D, 0.0D, 1.65D, 0.52D, 1.95D, 0.5D);

        // Консольне розширення прямокутної рами під кабіну
        LepGeo.boxTiled(t, 1.65D, 0.92D, CAB_CW - 0.25D, 1.35D, 0.07D, 1.40D, 0.5D);
        double vFloor = CAB_V0 - 0.10D;
        LepGeo.boxTiled(t, (CAB_U0 + CAB_U1) * 0.5D - 0.30D, vFloor, CAB_CW,
                           1.48D, 0.09D, CAB_HW + 0.16D, 0.5D);
        LepGeo.beam(t, 1.15D, 0.95D, CAB_CW - 0.50D, CAB_U1 - 0.35D, vFloor, CAB_CW - 0.50D, 0.22D);
        LepGeo.beam(t, 1.15D, 0.95D, CAB_CW + 0.50D, CAB_U1 - 0.35D, vFloor, CAB_CW + 0.50D, 0.22D);
        LepGeo.beam(t, 0.45D, 2.20D, 1.05D,         CAB_U0 + 0.35D, vFloor, CAB_CW - 0.44D, 0.18D);

        t.draw();
    }

    private static void buildRotTint() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double bottomCone = -(PLAT - Y_LOW_PLAT - 0.75D);
        polyPrismY(t, 0.0D, 0.0D, 1.25D, 0.20D, 0.0D, 0.0D, 0.68D, bottomCone, 16);

        double colTop = PortCraneKin.CW0V + 0.45D;
        frustum(t, -0.08D, 0.0D, 1.26D, 1.12D, 0.98D,
                   -0.38D, 0.0D, 0.84D, 0.80D, colTop);

        double[] bandV = { 4.50D, 8.00D, 11.40D, 13.80D };
        for (double bv : bandV) {
            double f  = (bv - 0.98D) / (colTop - 0.98D);
            double cu = -0.08D + (-0.38D + 0.08D) * f;
            double hu =  1.26D + (0.84D - 1.26D) * f + 0.07D;
            double hw =  1.12D + (0.80D - 1.12D) * f + 0.07D;
            LepGeo.boxTiled(t, cu, bv, 0.0D, hu, 0.12D, hw, 0.5D);
        }

        // Задня будка машинного відділення (глуха без вікон)
        LepGeo.boxTiled(t, -3.90D, 4.22D, 0.0D, 2.35D, 1.32D, 2.05D, 0.5D);
        for (double ru = -6.05D; ru <= -1.75D; ru += 0.42D) {
            for (int c = -1; c <= 1; c += 2) {
                LepGeo.box(t, ru, 4.22D, c * 2.07D, 0.035D, 1.26D, 0.025D);
            }
        }
        for (double rw = -1.80D; rw <= 1.80D; rw += 0.45D) {
            LepGeo.box(t, -6.27D, 4.22D, rw, 0.025D, 1.26D, 0.035D);
        }
        LepGeo.boxTiled(t, -3.92D, 5.62D, 0.0D, 2.48D, 0.08D, 2.20D, 0.5D);

        LepGeo.box(t, PortCraneKin.C0U + 0.15D, PortCraneKin.C0V, 0.0D, 0.85D, 0.62D, 1.02D);
        LepGeo.box(t, PortCraneKin.CW0U - 0.15D, PortCraneKin.CW0V, 0.0D, 0.72D, 0.55D, 0.96D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, PortCraneKin.B0U - 0.30D, PortCraneKin.B0V, c * 0.88D, 0.88D, 0.54D, 0.16D);
        }
        LepGeo.box(t, PortCraneKin.L0U - 0.30D, PortCraneKin.L0V, 0.0D, 0.68D, 0.46D, 0.64D);

        t.draw();
    }

    private static void buildRotDark() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        cylinderW(t, PortCraneKin.B0U,  PortCraneKin.B0V,  -1.10D, 1.10D, 0.18D, 10);
        cylinderW(t, PortCraneKin.C0U,  PortCraneKin.C0V,  -1.18D, 1.18D, 0.19D, 10);
        cylinderW(t, PortCraneKin.CW0U, PortCraneKin.CW0V, -1.08D, 1.08D, 0.18D, 10);
        cylinderW(t, PortCraneKin.L0U,  PortCraneKin.L0V,  -0.74D, 0.74D, 0.17D, 10);

        // 1. Вхідна драбина з круглої галереї порталу (+w сторона) на допоміжну вхідну площадку крана
        LepGeo.beam(t, -2.05D, 0.00D, 2.70D, -2.05D, 1.55D, 2.70D, 0.042D);
        LepGeo.beam(t, -1.45D, 0.00D, 2.70D, -1.45D, 1.55D, 2.70D, 0.042D);
        for (int i = 1; i <= 3; i++) {
            double rv = 0.25D * i;
            LepGeo.beam(t, -2.05D, rv, 2.70D, -1.45D, rv, 2.70D, 0.032D);
        }

        // Перила прямокутної палуби основи (відкриті проходи на вхідній площадці, до будки, до кабіни і до драбини башти)
        railing(t, -2.30D, 0.98D,  1.96D, -2.30D, 0.98D,  2.70D, 0.84D, 1);
        railing(t, -1.20D, 0.98D,  2.70D, -1.20D, 0.98D,  1.96D, 0.84D, 1);
        railing(t, -1.20D, 0.98D,  1.96D,  2.15D, 0.98D,  1.96D, 0.84D, 3);
        railing(t,  2.15D, 0.98D, -1.96D,  2.15D, 0.98D,  0.65D, 0.84D, 3);
        railing(t, -2.30D, 0.98D, -1.96D, -2.30D, 0.98D,  1.96D, 0.84D, 4);
        // -w борт палуби: відкритий прохід на сходи будки (-2.30..-1.65) та відкритий вихід до драбини башти (-1.20..-0.40)
        railing(t, -0.40D, 0.98D, -1.96D,  2.15D, 0.98D, -1.96D, 0.84D, 2);

        // 2. СХОДИ ДО ДВЕРЕЙ БУДКИ (сходи приходять на u = -3.35, і ДВЕРІ стоять рівно на u = -3.35!)
        double deckY = 2.90D;
        stairFlight(t, -2.05D, 0.98D, -2.18D, -3.35D, deckY, -2.18D, 0.34D, 0.84D, 7);
        railing(t, -6.55D, deckY, -2.32D, -3.72D, deckY, -2.32D, 0.88D, 3);
        railing(t, -2.98D, deckY, -2.32D, -1.55D, deckY, -2.32D, 0.88D, 2);
        railing(t, -6.55D, deckY, -2.32D, -6.55D, deckY,  2.32D, 0.88D, 4);
        railing(t, -6.55D, deckY,  2.32D, -1.55D, deckY,  2.32D, 0.88D, 4);

        // Двері будки рівно навпроти виходу зі сходів (u = -3.35), з ручкою та луткою!
        LepGeo.box(t, -3.35D, 3.85D, -2.07D, 0.44D, 0.92D, 0.03D);
        LepGeo.box(t, -3.50D, 3.82D, -2.10D, 0.04D, 0.14D, 0.03D); // ручка дверей
        // Табличка TAKRAF зміщена вбік від дверей (u = -5.15)
        LepGeo.box(t, -5.15D, 4.10D, -2.08D, 0.95D, 0.22D, 0.03D);
        LepGeo.box(t, -3.90D, 4.10D,  2.08D, 1.05D, 0.22D, 0.03D);

        // 3. СЕРЕДНЯ ТА ВЕРХНЯ ПЛАТФОРМИ БАШТИ + ЛОГІЧНІ ДРАБИНИ З ВХІДНИМ МІСТКОМ
        double midPlatV = 8.00D;
        double topPlatV = 13.80D;

        // Допоміжний винесений місток на рівні палуби (v = 0.98) під нижню драбину башти (-w),
        // щоб на драбину заходили прямо з палуби без стрибків у повітря
        LepGeo.box(t, -0.80D, 0.98D, -2.15D, 0.55D, 0.05D, 0.45D);
        railing(t, -1.35D, 0.98D, -2.60D, -0.25D, 0.98D, -2.60D, 0.84D, 1);
        railing(t, -1.35D, 0.98D, -1.96D, -1.35D, 0.98D, -2.60D, 0.84D, 1);
        railing(t, -0.25D, 0.98D, -1.96D, -0.25D, 0.98D, -2.60D, 0.84D, 1);

        // Середня платформа (~середина основної стійки башти)
        LepGeo.box(t, -0.30D, midPlatV, 0.0D, 1.65D, 0.05D, 2.05D);
        for (int cu = -1; cu <= 1; cu += 2) {
            for (int cw = -1; cw <= 1; cw += 2) {
                LepGeo.beam(t, cu * 0.90D, midPlatV - 1.15D, cw * 0.85D,
                               cu * 1.65D, midPlatV - 0.04D, cw * 1.85D, 0.10D);
            }
        }
        // Перила середньої платформи (з чистими відкритими воротами під нижню і верхню драбини на -w грані)
        railing(t, -1.95D, midPlatV,  2.05D,  1.35D, midPlatV,  2.05D, 0.84D, 3);
        railing(t, -1.95D, midPlatV, -2.05D, -1.95D, midPlatV,  2.05D, 0.84D, 3);
        railing(t,  1.35D, midPlatV, -2.05D,  1.35D, midPlatV,  2.05D, 0.84D, 3);
        // -w сторона: ворота (-1.20..-0.40) для виходу з нижньої драбини, ворота (+0.10..+0.90) для входу на верхню драбину
        railing(t, -1.95D, midPlatV, -2.05D, -1.20D, midPlatV, -2.05D, 0.84D, 1);
        railing(t, -0.40D, midPlatV, -2.05D,  0.10D, midPlatV, -2.05D, 0.84D, 1);
        railing(t,  0.90D, midPlatV, -2.05D,  1.35D, midPlatV, -2.05D, 0.84D, 1);

        // Верхня платформа (під вузлом кріплення противаги та відтяжки)
        LepGeo.box(t, -0.32D, topPlatV, 0.0D, 1.55D, 0.05D, 1.95D);
        for (int cu = -1; cu <= 1; cu += 2) {
            for (int cw = -1; cw <= 1; cw += 2) {
                LepGeo.beam(t, cu * 0.72D, topPlatV - 1.00D, cw * 0.72D,
                               cu * 1.50D, topPlatV - 0.04D, cw * 1.75D, 0.09D);
            }
        }
        railing(t, -1.87D, topPlatV,  1.95D,  1.23D, topPlatV,  1.95D, 0.84D, 3);
        railing(t, -1.87D, topPlatV, -1.95D, -1.87D, topPlatV,  1.95D, 0.84D, 3);
        railing(t, -1.87D, topPlatV, -1.95D,  0.10D, topPlatV, -1.95D, 0.84D, 2);
        railing(t,  0.90D, topPlatV, -1.95D,  1.23D, topPlatV, -1.95D, 0.84D, 1);
        railing(t,  1.23D, topPlatV, -1.95D,  1.23D, topPlatV, -0.62D, 0.84D, 1);
        railing(t,  1.23D, topPlatV,  0.62D,  1.23D, topPlatV,  1.95D, 0.84D, 1);

        // Дві вертикальні драбини із захисною кліткою (клітка починається на 2.15 м вище настилу для вільного входу!)
        cagedVerticalLadder(t, -0.80D, -2.02D, 0.98D,    midPlatV, 0.28D, 0.0D, -1.0D, 3.10D, 0.56D);
        for (double bv = 2.60D; bv <= 6.80D; bv += 2.10D) {
            LepGeo.beam(t, -1.08D, bv, -1.00D, -1.08D, bv, -2.02D, 0.04D);
            LepGeo.beam(t, -0.52D, bv, -1.00D, -0.52D, bv, -2.02D, 0.04D);
        }
        cagedVerticalLadder(t,  0.50D, -1.92D, midPlatV, topPlatV, 0.28D, 0.0D, -1.0D, 10.15D, 0.56D);
        for (double bv = 9.50D; bv <= 12.60D; bv += 1.55D) {
            LepGeo.beam(t, 0.22D, bv, -0.86D, 0.22D, bv, -1.92D, 0.04D);
            LepGeo.beam(t, 0.78D, bv, -0.86D, 0.78D, bv, -1.92D, 0.04D);
        }

        // Перехідний трап з верхньої платформи башти на початок відтяжки (C0)
        stairFlight(t, 1.15D, topPlatV, 0.0D, PortCraneKin.C0U + 0.55D, PortCraneKin.C0V + 0.28D, 0.0D, 0.36D, 0.75D, 3);

        // Дві задні діагональні тяги-розкоси від середньої платформи башти до даху будки
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, -1.85D, midPlatV - 0.05D, c * 1.45D,
                           -6.05D, 5.65D, c * 1.85D, 0.095D);
        }

        // 4. Головна вантажна лебідка на даху будки + верхній блок башти
        LepGeo.box(t, -2.95D, 5.80D, 0.0D, 1.15D, 0.12D, 1.25D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, -2.95D, 6.22D, c * 1.10D, 0.95D, 0.42D, 0.10D);
        }
        cylinderW(t, -3.25D, 6.28D, -0.95D, 0.95D, 0.44D, 16);
        cylinderW(t, -2.25D, 6.22D, -0.82D, 0.82D, 0.34D, 14);
        LepGeo.box(t, -3.25D, 6.28D, -1.45D, 0.42D, 0.36D, 0.32D);
        LepGeo.beam(t, -1.95D, 5.75D, -0.45D, -1.55D, 6.55D, -0.45D, 0.10D);
        LepGeo.beam(t, -1.95D, 5.75D,  0.45D, -1.55D, 6.55D,  0.45D, 0.10D);
        cylinderW(t, -1.55D, 6.55D, -0.35D, 0.35D, 0.28D, 12);

        double headU = PortCraneKin.C0U + 0.35D;
        double headV = PortCraneKin.C0V + 1.15D;
        LepGeo.beam(t, PortCraneKin.C0U, PortCraneKin.C0V + 0.35D, -0.46D, headU, headV, -0.38D, 0.14D);
        LepGeo.beam(t, PortCraneKin.C0U, PortCraneKin.C0V + 0.35D,  0.46D, headU, headV,  0.38D, 0.14D);
        LepGeo.beam(t, headU, headV, -0.42D, headU, headV, 0.42D, 0.12D);
        cylinderW(t, headU, headV, -0.32D, -0.10D, 0.38D, 14);
        cylinderW(t, headU, headV,  0.10D,  0.32D, 0.38D, 14);

        t.draw();
    }

    // =========================================================================
    //  СТРІЛОВА СИСТЕМА, ШЕСТИГРАННА ПРОТИВАГА ТА МЕХАНІЗМ ВИЛЬОТУ
    // =========================================================================

    private static void buildBoomTint(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu  = s[PortCraneKin.TU],  tv  = s[PortCraneKin.TV];

        // 1. Нижня балка — стріла B0 → J1 (без зайвої драбини посередині!)
        double[] bFrac = { 0.00D, 0.36D, 0.72D, 1.00D };
        double[] bHW   = { 0.24D, 0.36D, 0.30D, 0.22D };
        double[] bDep  = { 0.52D, 1.42D, 0.96D, 0.54D };
        for (int c = -1; c <= 1; c += 2) {
            multiTaperBeam(t, PortCraneKin.B0U, PortCraneKin.B0V, j1u, j1v, c * 0.62D, bFrac, bHW, bDep);
        }
        for (int i = 1; i < 6; i++) {
            double f  = i / 6.0D;
            double pu = PortCraneKin.B0U + (j1u - PortCraneKin.B0U) * f;
            double pv = PortCraneKin.B0V + (j1v - PortCraneKin.B0V) * f;
            LepGeo.beam(t, pu, pv, -0.62D, pu, pv, 0.62D, 0.34D);
        }
        // Площадка обслуговування шарніра J1
        LepGeo.box(t, j1u - 0.14D, j1v - 0.40D, 0.0D, 0.72D, 0.06D, 1.12D);

        // 2. Верхня балка — хобот J1 → J2 → T
        double[] jFrac = { 0.00D, 0.45D, 1.00D };
        double[] jHW   = { 0.34D, 0.28D, 0.20D };
        double[] jDep  = { 1.26D, 0.82D, 0.34D };
        for (int c = -1; c <= 1; c += 2) {
            double w = c * 0.50D;
            multiTaperBeam(t, j2u, j2v, tu, tv, w, jFrac, jHW, jDep);
            multiTaperBeam(t, j1u, j1v, j2u, j2v, w,
                new double[] { 0.0D, 1.0D }, new double[] { 0.22D, 0.34D }, new double[] { 0.54D, 1.16D });
            double midTu = tu + (j1u - tu) * 0.46D;
            double midTv = tv + (j1v - tv) * 0.46D + 0.04D;
            LepGeo.beam(t, j1u, j1v, w, midTu, midTv, w, 0.32D);
        }
        LepGeo.beam(t, j2u, j2v, -0.50D, j2u, j2v, 0.50D, 0.46D);
        LepGeo.beam(t, j1u, j1v, -0.50D, j1u, j1v, 0.50D, 0.42D);
        LepGeo.beam(t, tu,  tv,  -0.50D, tu,  tv,  0.50D, 0.30D);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, j2u - 0.15D, j2v - 0.15D, c * 0.92D, 0.62D, 0.05D, 0.46D);
        }

        // 3. Верхня відтяжка C0 → J2
        for (int c = -1; c <= 1; c += 2) {
            multiTaperBeam(t, PortCraneKin.C0U, PortCraneKin.C0V, j2u, j2v, c * 0.54D,
                new double[] { 0.0D, 1.0D }, new double[] { 0.16D, 0.15D }, new double[] { 0.52D, 0.42D });
        }
        for (int i = 1; i < 10; i++) {
            double f  = i / 10.0D;
            double pu = PortCraneKin.C0U + (j2u - PortCraneKin.C0U) * f;
            double pv = PortCraneKin.C0V + (j2v - PortCraneKin.C0V) * f;
            LepGeo.beam(t, pu, pv, -0.54D, pu, pv, 0.54D, 0.14D);
        }

        // 4. Рухома шестигранна противага
        double[] cw = PortCraneKin.counterweightEnd(theta);
        for (int c = -1; c <= 1; c += 2) {
            multiTaperBeam(t, PortCraneKin.CW0U, PortCraneKin.CW0V, cw[0], cw[1], c * 0.68D,
                new double[] { 0.0D, 1.0D }, new double[] { 0.22D, 0.18D }, new double[] { 0.62D, 0.46D });
        }
        LepGeo.beam(t, (PortCraneKin.CW0U + cw[0]) * 0.5D, (PortCraneKin.CW0V + cw[1]) * 0.5D, -0.68D,
                       (PortCraneKin.CW0U + cw[0]) * 0.5D, (PortCraneKin.CW0V + cw[1]) * 0.5D,  0.68D, 0.22D);
        LepGeo.beam(t, cw[0], cw[1], -0.95D, cw[0], cw[1], 0.95D, 0.42D);

        prismW(t, cw[0], cw[1], -1.36D,  1.36D, 1.12D, 6, Math.PI / 6.0D);
        prismW(t, cw[0], cw[1], -1.44D, -1.36D, 1.18D, 6, Math.PI / 6.0D);
        prismW(t, cw[0], cw[1],  1.36D,  1.44D, 1.18D, 6, Math.PI / 6.0D);

        t.draw();
    }

    private static void buildBoomDark(double theta) {
        double[] s = PortCraneKin.solve(theta);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j1u = s[PortCraneKin.J1U], j1v = s[PortCraneKin.J1V];
        double j2u = s[PortCraneKin.J2U], j2v = s[PortCraneKin.J2V];
        double tu  = s[PortCraneKin.TU],  tv  = s[PortCraneKin.TV];

        cylinderW(t, j1u, j1v, -0.84D, 0.84D, 0.18D, 10);
        cylinderW(t, j2u, j2v, -0.84D, 0.84D, 0.18D, 10);
        cylinderW(t, j2u, j2v + 0.38D, -0.28D, 0.28D, 0.30D, 12);

        LepGeo.box(t, tu, tv - 0.18D, -0.26D, 0.26D, 0.30D, 0.04D);
        LepGeo.box(t, tu, tv - 0.18D,  0.26D, 0.26D, 0.30D, 0.04D);
        cylinderW(t, tu, tv - 0.18D, -0.22D, -0.04D, 0.28D, 12);
        cylinderW(t, tu, tv - 0.18D,  0.04D,  0.22D, 0.28D, 12);

        double j1pV = j1v - 0.34D;
        railing(t, j1u - 0.84D, j1pV, -1.08D, j1u + 0.56D, j1pV, -1.08D, 0.78D, 2);
        railing(t, j1u - 0.84D, j1pV,  1.08D, j1u + 0.56D, j1pV,  1.08D, 0.78D, 2);
        railing(t, j1u + 0.56D, j1pV, -1.08D, j1u + 0.56D, j1pV,  1.08D, 0.78D, 2);

        for (int c = -1; c <= 1; c += 2) {
            double wOuter = c * 1.36D;
            double j2pV   = j2v - 0.10D;
            railing(t, j2u - 0.75D, j2pV, wOuter, j2u + 0.45D, j2pV, wOuter, 0.78D, 2);
            railing(t, j2u + 0.45D, j2pV, c * 0.50D, j2u + 0.45D, j2pV, wOuter, 0.78D, 1);
            railing(t, j2u - 0.75D, j2pV, c * 0.50D, j2u - 0.75D, j2pV, wOuter, 0.78D, 1);
        }

        // Тільки верхня драбина із захисною кліткою вздовж відтяжки (C0 → J2) — без драбини в середній стрілі!
        angledCagedLadder(t, PortCraneKin.C0U + 0.35D, PortCraneKin.C0V + 0.30D, j2u - 0.35D, j2v + 0.28D, 0.46D, 0.68D, 14);

        // Механізм зміни вильоту (L0 → M)
        double[] m  = PortCraneKin.boomLuffPoint(s);
        double du   = m[0] - PortCraneKin.L0U;
        double dv   = m[1] - PortCraneKin.L0V;
        double dist = Math.sqrt(du * du + dv * dv);
        if (dist > 0.2D) {
            double dirU = du / dist, dirV = dv / dist;
            double gearEndU = PortCraneKin.L0U + dirU * 1.45D;
            double gearEndV = PortCraneKin.L0V + dirV * 1.45D;
            LepGeo.beam(t, PortCraneKin.L0U - dirU * 0.55D, PortCraneKin.L0V - dirV * 0.55D, 0.0D,
                           gearEndU, gearEndV, 0.0D, 0.58D);
            double slEndU = PortCraneKin.L0U + dirU * Math.min(4.20D, dist * 0.62D);
            double slEndV = PortCraneKin.L0V + dirV * Math.min(4.20D, dist * 0.62D);
            LepGeo.beam(t, gearEndU, gearEndV, 0.0D, slEndU, slEndV, 0.0D, 0.36D);
            LepGeo.beam(t, PortCraneKin.L0U, PortCraneKin.L0V, -0.16D, m[0], m[1], -0.16D, 0.16D);
            LepGeo.beam(t, PortCraneKin.L0U, PortCraneKin.L0V,  0.16D, m[0], m[1],  0.16D, 0.16D);
        }
        cylinderW(t, m[0], m[1], -0.78D, 0.78D, 0.17D, 10);

        // Балансувальна тяга противаги
        double[] cr = PortCraneKin.counterweightCrank(theta);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, PortCraneKin.CW0U, PortCraneKin.CW0V, c * 0.68D,
                           cr[0], cr[1], c * 0.68D, 0.14D);
            LepGeo.beam(t, cr[0], cr[1], c * 0.68D, m[0], m[1], c * 0.68D, 0.085D);
        }

        t.draw();
    }

    // =========================================================================
    //  КАБІНА ОПЕРАТОРА ТА ЗАСКЛЕННЯ
    // =========================================================================

    private static void drawCab(boolean open, boolean dark) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double uBack     = CAB_U0;
        double uBotFront = CAB_U1 - 0.35D;
        double uTopFront = CAB_U1 + 0.30D;
        double vBot      = CAB_V0;
        double vMid      = CAB_V0 + 0.90D;
        double vTop      = CAB_V1;
        double cw        = CAB_CW;
        double w0        = cw - CAB_HW;
        double w1        = cw + CAB_HW;

        if (!dark) {
            LepGeo.boxTiled(t, (uBack + uBotFront) * 0.5D, vBot + 0.04D, cw,
                               (uBotFront - uBack) * 0.5D, 0.05D, CAB_HW, 0.5D);
            LepGeo.boxTiled(t, (uBack + uTopFront) * 0.5D, vTop, cw,
                               (uTopFront - uBack) * 0.5D + 0.06D, 0.07D, CAB_HW + 0.06D, 0.5D);
            LepGeo.boxTiled(t, uBack + 0.05D, (vBot + vTop) * 0.5D, cw,
                               0.05D, (vTop - vBot) * 0.5D, CAB_HW, 0.5D);

            for (int c = -1; c <= 1; c += 2) {
                double w = cw + c * (CAB_HW - 0.04D);
                LepGeo.beam(t, uBack + 0.05D, vBot, w, uBack + 0.05D, vTop, w, 0.063D);
                LepGeo.beam(t, uBotFront,     vBot, w, uBotFront,     vMid, w, 0.063D);
                LepGeo.beam(t, uBotFront,     vMid, w, uTopFront,     vTop, w, 0.063D);
            }
            LepGeo.beam(t, uBotFront, vMid, w0, uBotFront, vMid, w1, 0.063D);
            LepGeo.beam(t, uTopFront, vTop, w0, uTopFront, vTop, w1, 0.072D);
            if (!open) {
                LepGeo.boxTiled(t, uBotFront - 0.03D, (vBot + vMid) * 0.5D, cw,
                                   0.04D, (vMid - vBot) * 0.5D, CAB_HW, 0.5D);
                for (int c = -1; c <= 1; c += 2) {
                    LepGeo.boxTiled(t, (uBack + uBotFront) * 0.5D, (vBot + vMid) * 0.5D,
                                       cw + c * (CAB_HW - 0.03D),
                                       (uBotFront - uBack) * 0.5D, (vMid - vBot) * 0.5D, 0.04D, 0.5D);
                }
            }
        } else {
            double catY      = vBot - 0.14D;
            double frameTopY = 0.98D;
            LepGeo.box(t, (uBack + uBotFront) * 0.5D - 0.15D, catY, cw - 0.10D,
                          1.52D, 0.04D, CAB_HW + 0.42D);
            double stW = w0 - 0.32D;
            stairFlight(t, 1.00D, frameTopY, stW, uBack + 0.42D, catY, stW, 0.28D, 0.78D, 7);
            LepGeo.box(t, (1.00D + uBack + 0.42D) * 0.5D + 0.22D, catY, stW, 0.36D, 0.04D, 0.30D);

            railing(t, uBack + 0.72D, catY, w0 - 0.04D, uBotFront + 0.14D, catY, w0 - 0.04D, 0.78D, 2);
            railing(t, uBack - 0.14D, catY, w1 + 0.24D, uBotFront + 0.14D, catY, w1 + 0.24D, 0.78D, 3);
            railing(t, uBotFront + 0.14D, catY, w0 - 0.04D, uBotFront + 0.14D, catY, w1 + 0.24D, 0.78D, 2);

            for (int c = -1; c <= 1; c += 2) {
                LepGeo.box(t, uBotFront - 0.35D, vBot + 0.40D, cw + c * 0.43D, 0.17D, 0.36D, 0.19D);
            }
        }
        t.draw();
    }

    private static void drawGlass() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double uBack     = CAB_U0 + 0.12D;
        double uBotFront = CAB_U1 - 0.35D;
        double uTopFront = CAB_U1 + 0.30D;
        double vMid      = CAB_V0 + 0.91D;
        double vTop      = CAB_V1 - 0.05D;
        double cw        = CAB_CW;
        double w0        = cw - (CAB_HW - 0.02D);
        double w1        = cw + (CAB_HW - 0.02D);

        t.setNormal(0.90F, -0.37F, 0.0F);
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
                t.addVertexWithUV(uBack,     vTop, w, 1, 0);
                t.addVertexWithUV(uBack,     vMid, w, 1, 1);
            } else {
                t.addVertexWithUV(uBack,     vMid, w, 0, 1);
                t.addVertexWithUV(uBack,     vTop, w, 0, 0);
                t.addVertexWithUV(uTopFront, vTop, w, 1, 0);
                t.addVertexWithUV(uBotFront, vMid, w, 1, 1);
            }
        }
        t.draw();
    }

    // =========================================================================
    //  ПОЛІСПАСТ ЛЕБІДКИ ТА ПЛАВНИЙ КОВАНИЙ ГАК
    // =========================================================================

    private static void drawRopesAndHook(double[] sol, double hy) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double j2u = sol[PortCraneKin.J2U], j2v = sol[PortCraneKin.J2V];
        double tu  = sol[PortCraneKin.TU],  tv  = sol[PortCraneKin.TV];

        double drumU    = -3.25D, drumV    = 6.60D;
        double exitBlkU = -1.55D, exitBlkV = 6.72D;
        double headBlkU = PortCraneKin.C0U + 0.35D;
        double headBlkV = PortCraneKin.C0V + 1.38D;
        double j2BlkU   = j2u;
        double j2BlkV   = j2v + 0.62D;
        double tipBlkU  = tu;
        double tipBlkV  = tv - 0.18D;

        for (int c = -1; c <= 1; c += 2) {
            double w = c * 0.14D;
            LepGeo.beam(t, drumU,    drumV,    w, exitBlkU, exitBlkV, w, 0.042D);
            LepGeo.beam(t, exitBlkU, exitBlkV, w, headBlkU, headBlkV, w, 0.042D);
            LepGeo.beam(t, headBlkU, headBlkV, w, j2BlkU,   j2BlkV,   w, 0.042D);
            LepGeo.beam(t, j2BlkU,   j2BlkV,   w, tipBlkU,  tipBlkV,  w, 0.042D);
        }

        double hookTop = hy + TileEntityPortCrane.HOOK_TIP_DROP - PLAT;
        double ropeTop = tipBlkV - 0.18D;
        if (hookTop < ropeTop - 0.12D) {
            LepGeo.beam(t, tu - 0.13D, ropeTop, -0.10D, tu - 0.13D, hookTop - 0.15D, -0.10D, 0.042D);
            LepGeo.beam(t, tu + 0.13D, ropeTop, -0.10D, tu + 0.13D, hookTop - 0.15D, -0.10D, 0.042D);
            LepGeo.beam(t, tu - 0.13D, ropeTop,  0.10D, tu - 0.13D, hookTop - 0.15D,  0.10D, 0.042D);
            LepGeo.beam(t, tu + 0.13D, ropeTop,  0.10D, tu + 0.13D, hookTop - 0.15D,  0.10D, 0.042D);
        }

        double blockCy = hookTop - 0.26D;
        cylinderW(t, tu, blockCy, -0.14D, 0.14D, 0.22D, 14);
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.box(t, tu, blockCy, c * 0.18D, 0.23D, 0.26D, 0.038D);
        }
        LepGeo.box(t, tu, hookTop - 0.54D, 0.0D, 0.18D, 0.06D, 0.23D);
        cylinderW(t, tu, hookTop - 0.62D, -0.07D, 0.07D, 0.09D, 10);

        double arcCx = tu + 0.02D;
        double arcCy = hookTop - 0.85D;
        double arcR  = 0.19D;
        LepGeo.beam(t, tu, hookTop - 0.60D, 0.0D, arcCx - arcR * 0.25D, arcCy + arcR * 0.82D, 0.0D, 0.095D);

        final int HOOK_SEGS = 10;
        double aStart = Math.toRadians(115.0D);
        double aEnd   = Math.toRadians(378.0D);
        double prevU = arcCx + Math.cos(aStart) * arcR;
        double prevV = arcCy + Math.sin(aStart) * arcR;
        for (int i = 1; i <= HOOK_SEGS; i++) {
            double f   = (double) i / HOOK_SEGS;
            double ang = aStart + (aEnd - aStart) * f;
            double curU = arcCx + Math.cos(ang) * arcR;
            double curV = arcCy + Math.sin(ang) * arcR;
            double th = 0.085D + 0.045D * Math.sin(Math.PI * f) - 0.035D * Math.max(0.0D, f - 0.65D);
            LepGeo.beam(t, prevU, prevV, 0.0D, curU, curV, 0.0D, th);
            prevU = curU;
            prevV = curV;
        }
        LepGeo.beam(t, arcCx - arcR * 0.15D, arcCy + arcR * 0.72D, 0.0D,
                       prevU, prevV, 0.0D, 0.030D);

        t.draw();
    }
}