package com.sovietindustry.models;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.render.CranePlacementGhost;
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

    static {
        // підсвітка місця вантажу підключається сама, коли клієнт вперше завантажує модель крана
        CranePlacementGhost.register();
    }

    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK  =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation TEX_CABIN =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_cabin.png");

    private static final ResourceLocation TEX_PANEL =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_panel.png");
    private static final double PANEL_ATLAS = 64.0D;
    private static final double[] UV_CLUSTER  = { 0, 0, 32, 16 };
    private static final double[] UV_DASHFACE = { 32, 0, 48, 16 };
    private static final double[] UV_CASING   = { 48, 0, 64, 16 };
    private static final double[] UV_CONTOP   = { 0, 16, 16, 38 };
    private static final double[] UV_CONFACE  = { 16, 16, 32, 50 };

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
        mc.renderEngine.bindTexture(TEX_PANEL);
        drawCabPanel();
        mc.renderEngine.bindTexture(TEX_DARK);
        drawRopesAndHook(sol, hy);

        if (!cabOpen) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(0.78F, 0.92F, 1.0F, 0.42F);
            mc.renderEngine.bindTexture(TEX_CABIN);
            // скло не пише в буфер глибини, інакше воно ховає все, що видно крізь нього (напр. підсвітку місця вантажу)
            GL11.glDepthMask(false);
            drawGlass();
            GL11.glDepthMask(true);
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
        double cageEndV = vTop - 0.15D;
        for (double hv = cageStartV; hv < cageEndV - 0.25D; hv += 0.80D) {
            drawCageHoop(t, u, w, hv, hoopR, halfW, outU, outW, sideU, sideW, SEGS);
        }
        if (cageEndV > cageStartV + 0.2D) {
            drawCageHoop(t, u, w, cageEndV, hoopR, halfW, outU, outW, sideU, sideW, SEGS);
            double[] angs = { -Math.PI * 0.34D, 0.0D, Math.PI * 0.34D };
            for (double a : angs) {
                double cu = u + outU * Math.cos(a) * hoopR + sideU * Math.sin(a) * halfW;
                double cw = w + outW * Math.cos(a) * hoopR + sideW * Math.sin(a) * halfW;
                LepGeo.beam(t, cu, cageStartV, cw, cu, cageEndV, cw, 0.024D);
            }
        }
    }

    private static void drawCageHoop(Tessellator t,
                                     double u, double w, double hv, double hoopR, double sideR,
                                     double outU, double outW, double sideU, double sideW, int segs) {
        for (int i = 0; i < segs; i++) {
            double a0 = -0.5D * Math.PI + Math.PI * i / segs;
            double a1 = -0.5D * Math.PI + Math.PI * (i + 1) / segs;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            // Піввіпсе: вглиб (hoopR) і впоперек (sideR = півширина драбини) — кінці обручів лягають
            // точно на бічні рейки драбини, тому клітка більше не висить у повітрі.
            double p0u = u + outU * c0 * hoopR + sideU * s0 * sideR;
            double p0w = w + outW * c0 * hoopR + sideW * s0 * sideR;
            double p1u = u + outU * c1 * hoopR + sideU * s1 * sideR;
            double p1w = w + outW * c1 * hoopR + sideW * s1 * sideR;
            LepGeo.beam(t, p0u, hv, p0w, p1u, hv, p1w, 0.026D);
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

        // 1. Чотири ноги порталу з посиленими косинками та вузлами колін
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                // Опорна п'ята та анкерний фланець ноги
                LepGeo.boxTiled(t, sx * xFoot, Y_FOOT + 0.12D, sz * zFoot, 0.94D, 0.14D, 0.76D, 0.5D);
                LepGeo.boxTiled(t, sx * xFoot, Y_FOOT + 0.30D, sz * zFoot, 0.84D, 0.08D, 0.68D, 0.5D);

                frustum(t, sx * xFoot, sz * zFoot, 0.80D, 0.64D, Y_FOOT + 0.25D,
                           sx * xKnee, sz * zKnee, 0.72D, 0.64D, Y_KNEE);

                // Зварний вузол коліна: монолітна сталева голова + сідло під верхній розкіс (без сходинок/щілин)
                LepGeo.boxTiled(t, sx * xKnee, Y_KNEE, sz * zKnee, 0.78D, 0.54D, 0.70D, 0.5D);
                LepGeo.boxTiled(t, sx * xKnee, Y_KNEE + 0.52D, sz * zKnee, 0.82D, 0.06D, 0.74D, 0.5D);
                frustum(t, sx * xKnee, sz * zKnee, 0.68D, 0.62D, Y_KNEE + 0.52D,
                           sx * (xKnee + (diagTopR - xKnee) * 0.10D),
                           sz * (zKnee + (diagTopR - zKnee) * 0.10D),
                           0.52D, 0.52D, Y_KNEE + 1.05D);

                orientedTaperStrut(t,
                    sx * xKnee, Y_KNEE + 0.25D, sz * zKnee,
                    sx * diagTopR, Y_TOP_DRUM, sz * diagTopR,
                    0.50D, 0.52D,
                    0.34D, 0.36D);

                // Підкоси під коліном з фланцевими потовщеннями
                LepGeo.beam(t, sx * xKnee, Y_KNEE - 1.55D, sz * zKnee,
                               sx * (xKnee - 1.35D), Y_KNEE - 0.15D, sz * zKnee, 0.34D);
                LepGeo.beam(t, sx * xKnee, Y_KNEE - 1.55D, sz * zKnee,
                               sx * xKnee, Y_KNEE - 0.15D, sz * (zKnee - 1.35D), 0.34D);
            }
            // Поздовжні ригелі доведені впритул у вузол коліна + верхня/нижня полиці двотавра
            LepGeo.boxTiled(t, sx * xKnee, Y_KNEE, 0.0D, 0.64D, 0.48D, zKnee, 0.5D);
            LepGeo.boxTiled(t, sx * xKnee, Y_KNEE + 0.49D, 0.0D, 0.70D, 0.05D, zKnee - 0.65D, 0.5D);
            LepGeo.boxTiled(t, sx * xKnee, Y_KNEE - 0.49D, 0.0D, 0.70D, 0.05D, zKnee - 0.65D, 0.5D);
        }

        for (int sz = -1; sz <= 1; sz += 2) {
            LepGeo.boxTiled(t, 0.0D, Y_KNEE, sz * zKnee, xKnee, 0.48D, 0.58D, 0.5D);
            LepGeo.boxTiled(t, 0.0D, Y_KNEE + 0.49D, sz * zKnee, xKnee - 0.70D, 0.05D, 0.64D, 0.5D);
            LepGeo.boxTiled(t, 0.0D, Y_KNEE - 0.49D, sz * zKnee, xKnee - 0.70D, 0.05D, 0.64D, 0.5D);
        }

        // 2. Хрестовина у рівні коліна + нижня кругла платформа (Y_LOW_PLAT = 7.65)
        LepGeo.boxTiled(t, 0.0D, Y_KNEE, 0.0D, xKnee, 0.44D, 0.78D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, Y_KNEE, 0.0D, 0.78D, 0.44D, zKnee, 0.5D);
        ringY(t, 2.65D, 0.85D, Y_LOW_PLAT - 0.16D, Y_LOW_PLAT, 24);

        // Вхідний трап на Y_LOW_PLAT: подовжений у -Z (0.72..3.40), щоб без жодної щілини примикати до круга r=2.65
        LepGeo.boxTiled(t, 1.95D, Y_LOW_PLAT - 0.08D, 2.06D, 0.58D, 0.08D, 1.34D, 0.5D);

        // Квадратна площадка під сходами на Y_LOW_PLAT (-X сторона) для вільного підходу людини
        LepGeo.boxTiled(t, -2.50D, Y_LOW_PLAT - 0.08D, 1.475D, 0.90D, 0.08D, 0.575D, 0.5D);

        // 3. Перша (менша) кругла секція (Y_MID_RING = 10.45) + дві окремі площадки для маршів 2 і 3
        ringY(t, 2.15D, 1.25D, Y_MID_RING - 0.24D, Y_MID_RING, 24);
        // Площадка А (-X): прийом сходів з нижнього круга (z = -1.35..-0.35, x = -3.30..-1.65)
        LepGeo.boxTiled(t, -2.475D, Y_MID_RING - 0.12D, -0.85D, 0.825D, 0.12D, 0.50D, 0.5D);
        // Площадка Б (+X): окрема площадка під марш до верхньої опори (x = +1.65..+2.75, z = -1.30..+0.55)
        LepGeo.boxTiled(t,  2.20D,  Y_MID_RING - 0.12D, -0.375D, 0.55D, 0.12D, 0.925D, 0.5D);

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

        // 4. Друга (верхня) кругла секція — опорний барабан ОПК + окрема приймальна площадка В під ОПК (y = PLAT - 0.88)
        double platLowY = PLAT - 0.88D;
        ringY(t, rTopRingOut, rTopRingIn, platLowY, PLAT - 0.04D, 24);
        ringY(t, 3.05D, rTopRingOut - 0.05D, PLAT - 0.16D, PLAT - 0.04D, 24);

        // Приймальна площадка В на +X стороні опорного барабана (не зачіпає поворотну раму при будь-якому куті!)
        LepGeo.boxTiled(t, 3.50D, platLowY - 0.08D,  0.025D, 1.15D, 0.08D, 0.625D, 0.5D);
        LepGeo.boxTiled(t, 4.25D, platLowY - 0.08D, -0.95D,  0.40D, 0.08D, 0.35D,  0.5D);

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

        // Кабельна шахта-короб на +X нозі
        LepGeo.box(t, xKnee + 0.15D, 4.10D, zKnee * 0.85D, 0.38D, 0.55D, 0.30D);

        // 3. Перила площадок порталу
        // Нижня кругла платформа (Y_LOW_PLAT, r=2.60):
        //   Прохід 1 (до вхідного трапу): 13.32°..58.20°
        //   Прохід 2 (на квадратну площадку під марш 2): 127.95°..159.74° (z=0.90..2.05)
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D, -35.0D, 13.32D, 5);
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D,  58.20D, 127.95D, 6);
        // Ділянка 159.74°..188° пропущена: тут над кругом проходить марш 2, його власні поручні
        // замінюють перила круга (інакше вони пронизують сходи). Далі перила продовжуються після сходів.
        circularRailing(t, 2.60D, Y_LOW_PLAT, 0.85D, 188.0D, 325.0D, 12);
        // Бокові перила вхідного трапу на Y_LOW_PLAT — точно з'єднані з круговими перилами (13.32° і 58.20°)
        railing(t, 1.37D, Y_LOW_PLAT, 2.210D, 1.37D, Y_LOW_PLAT, 3.40D, 0.85D, 2);
        railing(t, 2.53D, Y_LOW_PLAT, 0.599D, 2.53D, Y_LOW_PLAT, 3.40D, 0.85D, 3);

        // Перила квадратної площадки під маршем 2 на Y_LOW_PLAT (x = -3.40..-1.60, z = 0.90..2.05)
        railing(t, -1.599D, Y_LOW_PLAT, 2.05D,  -3.40D,  Y_LOW_PLAT, 2.05D, 0.85D, 2);
        railing(t, -3.40D,  Y_LOW_PLAT, 2.05D,  -3.40D,  Y_LOW_PLAT, 0.90D, 0.85D, 1);
        railing(t, -3.40D,  Y_LOW_PLAT, 0.90D,  -3.21D,  Y_LOW_PLAT, 0.90D, 0.85D, 1);

        // Перший менший круг (Y_MID_RING, r=2.10):
        //   Прохід на площадку А (-X): 189.59°..219.99° (z=-1.35..-0.35)
        //   Прохід на площадку Б (+X): -38.25°..+15.18° (z=-1.30..+0.55)
        circularRailing(t, 2.10D, Y_MID_RING, 0.85D,  15.18D, 189.59D, 16);
        circularRailing(t, 2.10D, Y_MID_RING, 0.85D, 219.99D, 321.75D, 9);

        // Перила площадки А на Y_MID_RING (прийом маршу 2 на z = -0.35, x = -3.21..-2.49)
        railing(t, -2.071D, Y_MID_RING, -0.35D,  -2.49D, Y_MID_RING, -0.35D, 0.85D, 1);
        railing(t, -3.21D,  Y_MID_RING, -0.35D,  -3.30D, Y_MID_RING, -0.35D, 0.85D, 1);
        railing(t, -3.30D,  Y_MID_RING, -0.35D,  -3.30D, Y_MID_RING, -1.35D, 0.85D, 1);
        railing(t, -3.30D,  Y_MID_RING, -1.35D,  -1.608D, Y_MID_RING, -1.35D, 0.85D, 2);

        // Перила площадки Б на Y_MID_RING (старт маршу 3 з (2.70, -0.95) у +X)
        railing(t,  2.027D, Y_MID_RING,  0.55D,  2.75D, Y_MID_RING,  0.55D, 0.85D, 1);
        railing(t,  2.75D,  Y_MID_RING,  0.55D,  2.75D, Y_MID_RING, -0.59D, 0.85D, 1);
        railing(t,  1.649D, Y_MID_RING, -1.30D,  2.70D, Y_MID_RING, -1.30D, 0.85D, 1);

        // Перила приймальної площадки В біля ОПК (y = PLAT - 0.88, не дістають до ОПК!)
        double platLowY = PLAT - 0.88D;
        railing(t, 2.45D, platLowY,  0.65D, 4.65D, platLowY,  0.65D, 0.82D, 2);
        railing(t, 4.65D, platLowY,  0.65D, 4.65D, platLowY, -1.30D, 0.82D, 2);
        railing(t, 4.65D, platLowY, -1.30D, 3.85D, platLowY, -1.30D, 0.82D, 1);
        railing(t, 2.45D, platLowY, -0.60D, 3.85D, platLowY, -0.60D, 0.82D, 2);

        // Коротка вертикальна драбина з площадки В (platLowY) на галерею ОПК (PLAT - 0.04)
        LepGeo.beam(t, 3.08D, platLowY, -0.26D, 3.08D, PLAT + 0.10D, -0.26D, 0.040D);
        LepGeo.beam(t, 3.08D, platLowY,  0.26D, 3.08D, PLAT + 0.10D,  0.26D, 0.040D);
        for (int i = 1; i <= 3; i++) {
            double rv = platLowY + 0.22D * i;
            LepGeo.beam(t, 3.08D, rv, -0.26D, 3.08D, rv, 0.26D, 0.030D);
        }

        // 4. АКУРАТНІ ПРЯМІ СХОДИ ПОРТАЛУ (без зачіпання перил і текстур)
        // Марш 1: Земля біля колії -> вхідний трап нижньої платформи
        double gLandX = 1.95D, gLandY = 0.95D, gLandZ = gauge + 1.45D;
        LepGeo.box(t, gLandX, gLandY - 0.04D, gLandZ + 0.15D, 0.55D, 0.05D, 0.45D);
        stairFlight(t, gLandX, RAIL_TOP + 0.06D, gLandZ + 0.95D,
                       gLandX, gLandY, gLandZ + 0.10D, 0.42D, 0.82D, 3);
        stairFlight(t, gLandX, gLandY, gLandZ, 1.95D, Y_LOW_PLAT, 3.35D, 0.42D, 0.84D, 14);

        // Марш 2: Квадратна площадка нижньої платформи -> Площадка А першого круга
        stairFlight(t, -2.85D, Y_LOW_PLAT, 0.90D, -2.85D, Y_MID_RING, -0.35D, 0.36D, 0.82D, 9);

        // Марш 3: Площадка Б першого круга -> Приймальна площадка В під ОПК
        stairFlight(t,  2.70D, Y_MID_RING, -0.95D,  3.85D, platLowY, -0.95D, 0.36D, 0.82D, 7);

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

        // Посилений сталевий фланець-підкладка та косинки основи башти на поворотній рамі
        LepGeo.boxTiled(t, -0.08D, 1.08D, 0.0D, 1.42D, 0.12D, 1.28D, 0.5D);
        LepGeo.boxTiled(t, -0.08D, 1.24D, 0.0D, 1.34D, 0.06D, 1.20D, 0.5D);
        for (int cu = -1; cu <= 1; cu += 2) {
            for (int cw = -1; cw <= 1; cw += 2) {
                LepGeo.beam(t, -0.08D + cu * 1.38D, 1.02D, cw * 1.24D,
                               -0.08D + cu * 1.18D, 1.58D, cw * 1.05D, 0.14D);
            }
        }

        // Допоміжна вхідна площадка на +w краю поворотного столу (драбина приходить точно на галерею ОПК r=2.40..3.05)
        LepGeo.boxTiled(t, -1.50D, 0.92D, 2.20D, 0.45D, 0.07D, 0.25D, 0.5D);

        // Нижнє розширення палуби під кабіну та задні сходи кабіни (+w бік)
        LepGeo.boxTiled(t, -0.375D, 0.92D, 2.25D, 0.675D, 0.07D, 0.35D, 0.5D);
        LepGeo.boxTiled(t,  1.675D, 0.92D, 1.85D, 1.375D, 0.07D, 1.35D, 0.5D);

        // Нижня та верхня площадки під сходи машинного відділення (-w бік)
        LepGeo.boxTiled(t, -1.70D, 0.92D, -2.65D, 0.45D, 0.07D, 0.70D, 0.5D);
        LepGeo.boxTiled(t, -4.25D, 2.76D, -2.70D, 0.80D, 0.14D, 0.65D, 0.5D);
        LepGeo.beam(t, -4.85D, 0.95D, -1.65D, -4.85D, 2.68D, -3.15D, 0.18D);
        LepGeo.beam(t, -3.55D, 0.95D, -1.65D, -3.55D, 2.68D, -3.15D, 0.18D);

        // Несучі похилі підкоси та баластна підлога задньої будки
        for (int c = -1; c <= 1; c += 2) {
            LepGeo.beam(t, -1.65D, 0.85D, c * 1.65D, -6.30D, 2.68D, c * 1.65D, 0.30D);
            LepGeo.beam(t, -3.85D, 0.85D, c * 1.65D, -3.85D, 2.68D, c * 1.65D, 0.24D);
        }
        LepGeo.boxTiled(t, -4.05D, 2.76D, 0.0D, 2.55D, 0.14D, 2.35D, 0.5D);
        LepGeo.boxTiled(t, -4.35D, 1.82D, 0.0D, 1.65D, 0.52D, 1.95D, 0.5D);

        // Велика обхідна платформа під та за кабіною оператора (щоб людина могла вільно пройти навколо кабіни)
        double vFloor = CAB_V0 - 0.09D;
        LepGeo.boxTiled(t, 2.75D,  vFloor, 2.05D, 1.60D, 0.09D, 1.40D, 0.5D);
        LepGeo.boxTiled(t, 0.775D, vFloor, 2.30D, 0.425D, 0.09D, 1.15D, 0.5D);
        LepGeo.beam(t, 1.15D, 0.95D, 1.45D, 4.05D, vFloor - 0.04D, 1.45D, 0.22D);
        LepGeo.beam(t, 1.15D, 0.95D, 2.65D, 4.05D, vFloor - 0.04D, 2.95D, 0.22D);
        LepGeo.beam(t, 0.55D, 0.95D, 2.65D, 0.55D, vFloor - 0.04D, 2.65D, 0.18D);
        LepGeo.beam(t, 0.45D, 2.10D, 1.05D, 1.35D, vFloor - 0.04D, 1.25D, 0.18D);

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

        // 1. Вхідні драбини з верхньої галереї порталу (r=2.40..3.05):
        //    +w сторона — до кабіни, -w сторона — прямо до площадки драбини башти!
        LepGeo.beam(t, -1.80D, -0.04D,  2.40D, -1.80D, 1.65D,  2.40D, 0.042D);
        LepGeo.beam(t, -1.20D, -0.04D,  2.40D, -1.20D, 1.65D,  2.40D, 0.042D);
        LepGeo.beam(t, -0.65D, -0.04D, -2.75D, -0.65D, 1.65D, -2.75D, 0.042D);
        LepGeo.beam(t, -0.05D, -0.04D, -2.75D, -0.05D, 1.65D, -2.75D, 0.042D);
        for (int i = 1; i <= 3; i++) {
            double rv = -0.04D + 0.25D * i;
            LepGeo.beam(t, -1.80D, rv,  2.40D, -1.20D, rv,  2.40D, 0.032D);
            LepGeo.beam(t, -0.65D, rv, -2.75D, -0.05D, rv, -2.75D, 0.032D);
        }

        // Перила нижньої палуби основи (v = 0.98) — без перегородження проходу до задніх сходів кабіни!
        railing(t, -1.95D, 0.98D,  1.96D, -1.95D, 0.98D,  2.45D, 0.84D, 1);
        railing(t, -2.30D, 0.98D,  1.96D, -1.95D, 0.98D,  1.96D, 0.84D, 1);
        railing(t, -1.05D, 0.98D,  2.45D, -1.05D, 0.98D,  2.60D, 0.84D, 1);
        railing(t, -1.05D, 0.98D,  2.60D,  0.30D, 0.98D,  2.60D, 0.84D, 2);
        railing(t,  0.30D, 0.98D,  2.60D,  0.30D, 0.98D,  3.20D, 0.84D, 1);
        railing(t,  0.30D, 0.98D,  3.20D,  3.05D, 0.98D,  3.20D, 0.84D, 3);
        railing(t,  3.05D, 0.98D,  3.20D,  3.05D, 0.98D,  0.50D, 0.84D, 3);
        railing(t,  3.05D, 0.98D,  0.50D,  2.15D, 0.98D,  0.50D, 0.84D, 1);
        railing(t,  2.15D, 0.98D,  0.50D,  2.15D, 0.98D, -1.96D, 0.84D, 3);
        railing(t, -2.30D, 0.98D, -1.96D, -2.30D, 0.98D,  1.96D, 0.84D, 4);

        // -w борт палуби: вільний вхід на сходи будки (-2.15..-1.25) і прохід на площадку башти (-1.25..+0.05)
        railing(t, -2.30D, 0.98D, -1.96D, -2.15D, 0.98D, -1.96D, 0.84D, 1);
        railing(t, -2.15D, 0.98D, -1.96D, -2.15D, 0.98D, -2.40D, 0.84D, 1);
        railing(t, -2.15D, 0.98D, -3.35D, -1.25D, 0.98D, -3.35D, 0.84D, 1);
        railing(t, -1.25D, 0.98D, -3.35D, -1.25D, 0.98D, -2.75D, 0.84D, 1);
        railing(t,  0.05D, 0.98D, -1.96D,  2.15D, 0.98D, -1.96D, 0.84D, 2);

        // 2. ШИРОКІ СХОДИ ДО ДВЕРЕЙ БУДКИ + ПРОСТОРА ПЛАТФОРМА БІЛЯ ДВЕРЕЙ
        double deckY = 2.90D;
        stairFlight(t, -2.15D, 0.98D, -2.85D, -3.45D, deckY, -2.85D, 0.45D, 0.84D, 8);
        railing(t, -6.55D, deckY, -2.32D, -5.05D, deckY, -2.32D, 0.88D, 2);
        railing(t, -5.05D, deckY, -2.32D, -5.05D, deckY, -3.35D, 0.88D, 1);
        railing(t, -5.05D, deckY, -3.35D, -3.45D, deckY, -3.35D, 0.88D, 2);
        railing(t, -3.45D, deckY, -2.40D, -3.45D, deckY, -2.32D, 0.88D, 1);
        railing(t, -3.45D, deckY, -2.32D, -1.55D, deckY, -2.32D, 0.88D, 2);
        railing(t, -6.55D, deckY, -2.32D, -6.55D, deckY,  2.32D, 0.88D, 4);
        railing(t, -6.55D, deckY,  2.32D, -1.55D, deckY,  2.32D, 0.88D, 4);

        // Двері будки напроти верхньої площадки (u = -4.25), з ручкою та луткою
        LepGeo.box(t, -4.25D, 3.85D, -2.07D, 0.44D, 0.92D, 0.03D);
        LepGeo.box(t, -4.42D, 3.82D, -2.10D, 0.04D, 0.14D, 0.03D);
        LepGeo.box(t, -5.55D, 4.10D, -2.08D, 0.85D, 0.22D, 0.03D);
        LepGeo.box(t, -3.90D, 4.10D,  2.08D, 1.05D, 0.22D, 0.03D);

        // 2б. ЗАДНІ СХОДИ ДО ДВЕРЕЙ КАБІНИ + ПЕРИЛА ВЕЛИКОЇ ПЛАТФОРМИ ПІД КАБІНОЮ
        stairFlight(t, -0.90D, 0.98D, CAB_CW, 0.35D, CAB_V0, CAB_CW, 0.38D, 0.82D, 8);
        railing(t, 0.35D, CAB_V0, 3.45D, 4.35D, CAB_V0, 3.45D, 0.82D, 4);
        railing(t, 4.35D, CAB_V0, 3.45D, 4.35D, CAB_V0, 0.65D, 0.82D, 3);
        railing(t, 4.35D, CAB_V0, 0.65D, 1.15D, CAB_V0, 0.65D, 0.82D, 3);
        railing(t, 1.15D, CAB_V0, 0.65D, 1.15D, CAB_V0, 1.15D, 0.82D, 1);
        railing(t, 1.15D, CAB_V0, 1.15D, 0.35D, CAB_V0, 1.15D, 0.82D, 1);
        railing(t, 0.35D, CAB_V0, 1.15D, 0.35D, CAB_V0, 1.67D, 0.82D, 1);
        railing(t, 0.35D, CAB_V0, 2.43D, 0.35D, CAB_V0, 3.45D, 0.82D, 1);

        // 3. СЕРЕДНЯ ТА ВЕРХНЯ ПЛАТФОРМИ БАШТИ + ЛОГІЧНІ ДРАБИНИ З ПЛОЩАДКАМИ ДОСТУПУ
        double midPlatV = 8.00D;
        double topPlatV = 13.80D;

        // Допоміжна огороджена площадка на рівні палуби (v = 0.98) під нижню драбину башти (-w)
        // Прохід +0.05..-0.57 поруч із драбиною вільний, а ззаду (-0.65..-0.05) — вихід з драбини порталу!
        LepGeo.box(t, -0.60D, 0.98D, -2.35D, 0.65D, 0.05D, 0.40D);
        railing(t, -1.25D, 0.98D, -1.96D, -1.25D, 0.98D, -2.75D, 0.84D, 1);
        railing(t, -1.25D, 0.98D, -2.75D, -0.65D, 0.98D, -2.75D, 0.84D, 1);
        railing(t, -0.05D, 0.98D, -2.75D,  0.05D, 0.98D, -2.75D, 0.84D, 1);
        railing(t,  0.05D, 0.98D, -2.75D,  0.05D, 0.98D, -1.96D, 0.84D, 1);

        // Середня платформа (підкоси міцно врізані в колону башти)
        LepGeo.box(t, -0.30D, midPlatV, 0.0D, 1.65D, 0.05D, 2.05D);
        for (int cu = -1; cu <= 1; cu += 2) {
            double colU = cu < 0 ? -1.15D : 0.75D;
            double endU = cu < 0 ? -1.80D : 1.22D;
            for (int cw = -1; cw <= 1; cw += 2) {
                LepGeo.beam(t, colU, midPlatV - 1.15D, cw * 0.85D,
                               endU, midPlatV - 0.04D, cw * 1.90D, 0.11D);
            }
        }
        // Винесена площадка-балкон на midPlatV з боковим проходом (-0.25..+0.32) ПОВЗ верхню драбину!
        LepGeo.box(t, 0.40D, midPlatV, -2.40D, 0.65D, 0.05D, 0.35D);
        railing(t, -0.25D, midPlatV, -2.05D, -0.25D, midPlatV, -2.75D, 0.84D, 1);
        railing(t, -0.25D, midPlatV, -2.75D,  1.05D, midPlatV, -2.75D, 0.84D, 2);
        railing(t,  1.05D, midPlatV, -2.75D,  1.05D, midPlatV, -2.05D, 0.84D, 1);

        // Перила середньої платформи (ворота -1.20..-0.50 для нижньої драбини і прохід -0.25..+0.32 на балкон верхньої)
        railing(t, -1.95D, midPlatV,  2.05D,  1.35D, midPlatV,  2.05D, 0.84D, 3);
        railing(t, -1.95D, midPlatV, -2.05D, -1.95D, midPlatV,  2.05D, 0.84D, 3);
        railing(t,  1.35D, midPlatV, -2.05D,  1.35D, midPlatV,  2.05D, 0.84D, 3);
        railing(t, -1.95D, midPlatV, -2.05D, -1.20D, midPlatV, -2.05D, 0.84D, 1);
        railing(t, -0.50D, midPlatV, -2.05D, -0.25D, midPlatV, -2.05D, 0.84D, 1);
        railing(t,  1.05D, midPlatV, -2.05D,  1.35D, midPlatV, -2.05D, 0.84D, 1);
        // З'єднання поручнів нижньої драбини з перилами середньої платформи
        LepGeo.beam(t, -1.20D, midPlatV + 0.84D, -2.05D, -1.13D, midPlatV + 0.84D, -2.02D, 0.042D);
        LepGeo.beam(t, -0.50D, midPlatV + 0.84D, -2.05D, -0.57D, midPlatV + 0.84D, -2.02D, 0.042D);

        // Верхня платформа (усі 4 розкоси міцно врізані в колону + обв'язка балкою знизу)
        LepGeo.box(t, -0.32D, topPlatV, 0.0D, 1.55D, 0.05D, 2.05D);
        LepGeo.beam(t, -1.75D, topPlatV - 0.07D, -1.92D, -1.75D, topPlatV - 0.07D,  1.92D, 0.09D);
        LepGeo.beam(t,  1.12D, topPlatV - 0.07D, -1.92D,  1.12D, topPlatV - 0.07D,  1.92D, 0.09D);
        LepGeo.beam(t, -1.75D, topPlatV - 0.07D, -1.92D,  1.12D, topPlatV - 0.07D, -1.92D, 0.09D);
        LepGeo.beam(t, -1.75D, topPlatV - 0.07D,  1.92D,  1.12D, topPlatV - 0.07D,  1.92D, 0.09D);
        for (int cu = -1; cu <= 1; cu += 2) {
            double colU = cu < 0 ? -1.12D : 0.48D;
            double endU = cu < 0 ? -1.75D : 1.12D;
            for (int cw = -1; cw <= 1; cw += 2) {
                LepGeo.beam(t, colU, topPlatV - 1.20D, cw * 0.76D,
                               endU, topPlatV - 0.05D, cw * 1.92D, 0.11D);
            }
        }
        // Замкнуті перила верхньої платформи (відкриті ворота тільки для виходу з верхньої драбини +0.25..+0.95)
        railing(t, -1.87D, topPlatV,  2.05D,  1.23D, topPlatV,  2.05D, 0.84D, 3);
        railing(t, -1.87D, topPlatV, -2.05D, -1.87D, topPlatV,  2.05D, 0.84D, 3);
        railing(t, -1.87D, topPlatV, -2.05D,  0.25D, topPlatV, -2.05D, 0.84D, 2);
        railing(t,  0.95D, topPlatV, -2.05D,  1.23D, topPlatV, -2.05D, 0.84D, 1);
        railing(t,  1.23D, topPlatV, -2.05D,  1.23D, topPlatV,  2.05D, 0.84D, 3);
        LepGeo.beam(t, 0.25D, topPlatV + 0.84D, -2.05D, 0.32D, topPlatV + 0.84D, -2.02D, 0.042D);
        LepGeo.beam(t, 0.95D, topPlatV + 0.84D, -2.05D, 0.88D, topPlatV + 0.84D, -2.02D, 0.042D);

        // Дві вертикальні драбини із захисною кліткою (нижня на u=-0.85, верхня на u=+0.60)
        cagedVerticalLadder(t, -0.85D, -2.02D, 0.98D,    midPlatV, 0.28D, 0.0D, -1.0D, 3.10D, 0.56D);
        for (double bv = 2.60D; bv <= 6.80D; bv += 2.10D) {
            LepGeo.beam(t, -1.13D, bv, -1.00D, -1.13D, bv, -2.02D, 0.04D);
            LepGeo.beam(t, -0.57D, bv, -1.00D, -0.57D, bv, -2.02D, 0.04D);
        }
        cagedVerticalLadder(t,  0.60D, -2.02D, midPlatV, topPlatV, 0.28D, 0.0D, -1.0D, 10.15D, 0.56D);
        for (double bv = 9.50D; bv <= 12.60D; bv += 1.55D) {
            LepGeo.beam(t, 0.32D, bv, -0.84D, 0.32D, bv, -2.02D, 0.04D);
            LepGeo.beam(t, 0.88D, bv, -0.84D, 0.88D, bv, -2.02D, 0.04D);
        }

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
            // Підлога та дах кабіни
            LepGeo.boxTiled(t, (uBack + uBotFront) * 0.5D, vBot + 0.04D, cw,
                               (uBotFront - uBack) * 0.5D, 0.05D, CAB_HW, 0.5D);
            LepGeo.boxTiled(t, (uBack + uTopFront) * 0.5D, vTop, cw,
                               (uTopFront - uBack) * 0.5D + 0.06D, 0.07D, CAB_HW + 0.06D, 0.5D);
            // Сонцезахисний козирок над лобовим склом
            multiTaperBeam(t, uTopFront, vTop + 0.02D, uTopFront + 0.34D, vTop - 0.12D, cw,
                           new double[] { 0.0D, 1.0D },
                           new double[] { CAB_HW + 0.06D, CAB_HW + 0.04D },
                           new double[] { 0.07D, 0.045D });

            // Задня стінка з прорізом під двері (w = cw ± 0.38, v = vBot..4.98)
            LepGeo.boxTiled(t, uBack + 0.05D, (vBot + vTop) * 0.5D, cw - 0.615D,
                               0.05D, (vTop - vBot) * 0.5D, 0.235D, 0.5D);
            LepGeo.boxTiled(t, uBack + 0.05D, (vBot + vTop) * 0.5D, cw + 0.615D,
                               0.05D, (vTop - vBot) * 0.5D, 0.235D, 0.5D);
            LepGeo.boxTiled(t, uBack + 0.05D, vBot + 2.09D, cw,
                               0.05D, 0.36D, 0.38D, 0.5D);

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
            // Задні сталеві двері кабіни з віконцем, порогом, поручнями та ручкою
            LepGeo.box(t, uBack - 0.02D, vBot + 0.02D, cw, 0.09D, 0.025D, 0.42D);
            LepGeo.box(t, uBack + 0.03D, vBot + 0.525D, cw, 0.03D, 0.475D, 0.36D);
            LepGeo.box(t, uBack + 0.03D, vBot + 1.35D, cw - 0.30D, 0.03D, 0.35D, 0.06D);
            LepGeo.box(t, uBack + 0.03D, vBot + 1.35D, cw + 0.30D, 0.03D, 0.35D, 0.06D);
            LepGeo.box(t, uBack + 0.03D, vBot + 1.67D, cw, 0.03D, 0.04D, 0.36D);
            LepGeo.box(t, uBack - 0.01D, vBot + 0.85D, cw - 0.27D, 0.04D, 0.08D, 0.025D);
            for (int c = -1; c <= 1; c += 2) {
                LepGeo.beam(t, uBack - 0.05D, vBot + 0.40D, cw + c * 0.45D,
                               uBack - 0.05D, vBot + 1.45D, cw + c * 0.45D, 0.032D);
            }

            // Обладнання на даху та лобовому склі: вентиляція, фари, відбійник (двірник прибрано — не заважає огляду)
            LepGeo.box(t, uBack + 0.65D, vTop + 0.16D, cw, 0.36D, 0.10D, 0.44D);
            for (int c = -1; c <= 1; c += 2) {
                LepGeo.box(t, uTopFront + 0.10D, vTop + 0.04D, cw + c * 0.62D, 0.10D, 0.08D, 0.11D);
            }
            LepGeo.beam(t, uBotFront + 0.03D, vBot + 0.14D, w0, uBotFront + 0.03D, vBot + 0.14D, w1, 0.045D);

            // Інтер'єр кабіни: крісло машиніста, два пульти з важелями керування та панель приладів
            double seatU = TileEntityPortCrane.SEAT_U;
            LepGeo.box(t, seatU,          vBot + 0.18D, cw, 0.14D, 0.14D, 0.14D);
            LepGeo.box(t, seatU,          vBot + 0.35D, cw, 0.22D, 0.05D, 0.24D);
            LepGeo.box(t, seatU - 0.21D,  vBot + 0.66D, cw, 0.05D, 0.27D, 0.22D);
            for (int c = -1; c <= 1; c += 2) {
                LepGeo.box(t, seatU, vBot + 0.48D, cw + c * 0.25D, 0.18D, 0.03D, 0.04D);
                // Важелі-джойстики (корпуси пультів малюються в drawCabPanel з текстурою)
                double conW = cw + c * 0.48D;
                LepGeo.beam(t, uBotFront - 0.40D, vBot + 0.72D, conW,
                               uBotFront - 0.48D, vBot + 0.98D, conW - c * 0.04D, 0.030D);
                LepGeo.box(t, uBotFront - 0.48D, vBot + 1.00D, conW - c * 0.04D, 0.045D, 0.045D, 0.045D);
            }
            // Передній щиток і бокові пульти — див. drawCabPanel()
        }
        t.draw();
    }

    // =========================================================================
    //  ПРИЛАДОВА ПАНЕЛЬ ТА ПУЛЬТИ З ТЕКСТУРОЮ (crane_panel.png)
    // =========================================================================

    private static void drawCabPanel() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double uBotFront = CAB_U1 - 0.35D;
        double vBot      = CAB_V0;
        double cw        = CAB_CW;

        // Корпус щитка (нижче за скло) + похила панель приладів, повернута до машиніста
        double dashU = uBotFront - 0.16D;
        double dashHx = 0.14D, dashHy = 0.34D, dashHz = 0.34D;
        double dashTop = vBot + 0.08D + 2.0D * dashHy;
        panelBox(t, dashU, vBot + 0.08D + dashHy, cw, dashHx, dashHy, dashHz,
                 UV_CASING, UV_DASHFACE, UV_CASING);
        double zl = cw - dashHz, zr = cw + dashHz;
        double un = dashU - dashHx, uf = dashU + dashHx + 0.02D;
        double vn = dashTop, vf = dashTop + 0.11D;
        // 0.11 + 0.74 < vMid (0.90): панель не перекриває скло
        double[] uv = UV_CLUSTER;
        double u0 = (uv[0] + 0.05D) / PANEL_ATLAS, v0 = (uv[1] + 0.05D) / PANEL_ATLAS;
        double u1 = (uv[2] - 0.05D) / PANEL_ATLAS, v1 = (uv[3] - 0.05D) / PANEL_ATLAS;
        double nu = -(vf - vn), nv = (uf - un);
        double nl = Math.sqrt(nu * nu + nv * nv);
        t.setNormal((float) (nu / nl), (float) (nv / nl), 0.0F);
        t.addVertexWithUV(un, vn, zr, u1, v1);
        t.addVertexWithUV(uf, vf, zr, u1, v0);
        t.addVertexWithUV(uf, vf, zl, u0, v0);
        t.addVertexWithUV(un, vn, zl, u0, v1);

        // Бокові пульти: зверху — кнопки та екран, спереду — індикатори й замок
        for (int c = -1; c <= 1; c += 2) {
            double conW = cw + c * 0.48D;
            panelBox(t, uBotFront - 0.42D, vBot + 0.38D, conW, 0.22D, 0.34D, 0.16D,
                     UV_CONTOP, UV_CONFACE, UV_CASING);
        }
        t.draw();
    }

    /** Паралелепіпед із окремими ділянками атласу: верх, грань до машиніста (-u), решта граней. */
    private static void panelBox(Tessellator t, double cx, double cy, double cz,
                                 double hx, double hy, double hz,
                                 double[] top, double[] front, double[] side) {
        double x1 = cx - hx, x2 = cx + hx, y1 = cy - hy, y2 = cy + hy, z1 = cz - hz, z2 = cz + hz;
        double[] f = region(top);
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(x1, y2, z2, f[2], f[3]);
        t.addVertexWithUV(x2, y2, z2, f[2], f[1]);
        t.addVertexWithUV(x2, y2, z1, f[0], f[1]);
        t.addVertexWithUV(x1, y2, z1, f[0], f[3]);

        f = region(front);
        t.setNormal(-1, 0, 0);
        t.addVertexWithUV(x1, y1, z2, f[2], f[3]);
        t.addVertexWithUV(x1, y2, z2, f[2], f[1]);
        t.addVertexWithUV(x1, y2, z1, f[0], f[1]);
        t.addVertexWithUV(x1, y1, z1, f[0], f[3]);

        f = region(side);
        t.setNormal(0, 0, -1);
        t.addVertexWithUV(x1, y1, z1, f[0], f[3]);
        t.addVertexWithUV(x1, y2, z1, f[0], f[1]);
        t.addVertexWithUV(x2, y2, z1, f[2], f[1]);
        t.addVertexWithUV(x2, y1, z1, f[2], f[3]);
        t.setNormal(0, 0, 1);
        t.addVertexWithUV(x2, y1, z2, f[0], f[3]);
        t.addVertexWithUV(x2, y2, z2, f[0], f[1]);
        t.addVertexWithUV(x1, y2, z2, f[2], f[1]);
        t.addVertexWithUV(x1, y1, z2, f[2], f[3]);
        t.setNormal(1, 0, 0);
        t.addVertexWithUV(x2, y1, z1, f[0], f[3]);
        t.addVertexWithUV(x2, y2, z1, f[0], f[1]);
        t.addVertexWithUV(x2, y2, z2, f[2], f[1]);
        t.addVertexWithUV(x2, y1, z2, f[2], f[3]);
    }

    private static double[] region(double[] uv) {
        return new double[] {
            (uv[0] + 0.05D) / PANEL_ATLAS, (uv[1] + 0.05D) / PANEL_ATLAS,
            (uv[2] - 0.05D) / PANEL_ATLAS, (uv[3] - 0.05D) / PANEL_ATLAS
        };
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

        // Віконце в задніх дверях кабіни
        double uDoor = CAB_U0 + 0.03D;
        double vD0 = CAB_V0 + 1.00D, vD1 = CAB_V0 + 1.63D;
        t.setNormal(-1.0F, 0.0F, 0.0F);
        t.addVertexWithUV(uDoor, vD0, cw + 0.24D, 0, 1);
        t.addVertexWithUV(uDoor, vD1, cw + 0.24D, 0, 0);
        t.addVertexWithUV(uDoor, vD1, cw - 0.24D, 1, 0);
        t.addVertexWithUV(uDoor, vD0, cw - 0.24D, 1, 1);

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