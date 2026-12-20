package com.sovietindustry.models;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.TileEntityCraneKKS10;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * 3D model of the KKS-10 gantry crane: tubular A-frame legs on rail bogies, a double-cantilever triangular lattice bridge
 * passing through the leg heads, a hoist trolley with ropes and a hook, an operator cab hanging under the bridge next to
 * one leg and a caged ladder up to it.
 * Local axes (same as the gantry crane model): X is along the rails, Z is across the span (the bridge runs along Z), Y is up.
 */
@SideOnly(Side.CLIENT)
public class ModelGantryKKS10 {
    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation BOX = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_box.png");

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;

    /** Half width of the bridge at the level of its bottom chords. */
    private static final double BASE_X = 1.6D;
    private static final double GIRDER_H = 0.5D;

    private static final double TRACK_FLANGE_HALF = 0.34D;
    private static final double TRACK_DROP = 0.45D;

    private static final double LEG_FOOT_Z = 0.5D;
    private static final double LEG_TOP_X = BASE_X + 0.55D;
    private static final double COL_R = 0.19D;
    private static final double HEAD_RISE = 0.45D;
    private static final double LEG_BASE = RAIL_TOP + 0.5D;

    private static final double CAB_HX = 0.95D;
    private static final double CAB_HY = 1.05D;
    private static final double CAB_HZ = 1.15D;
    private static final double CAB_X = BASE_X + 1.75D;
    private static final double CAB_DROP = 2.9D;

    private static final int SIDES = 8;
    private static final double[] COS = new double[SIDES + 1];
    private static final double[] SIN = new double[SIDES + 1];

    static {
        for (int i = 0; i <= SIDES; i++) {
            double a = Math.PI * 2.0D * i / SIDES + Math.PI / SIDES;
            COS[i] = Math.cos(a);
            SIN[i] = Math.sin(a);
        }
    }

    private final Map<Integer, Integer> lists = new HashMap<Integer, Integer>();

    private static int key(int height, int span) {
        return height * 64 + span;
    }

    public void render(int height, int span, double trolleyZ, double hookH, float r, float g, float b) {
        render(height, span, trolleyZ, hookH, r, g, b, true);
    }

    public void render(int height, int span, double trolleyZ, double hookH, float r, float g, float b, boolean showHook) {
        Minecraft mc = Minecraft.getMinecraft();
        Integer id = lists.get(key(height, span));
        if (id == null) {
            int base = GLAllocation.generateDisplayLists(3);
            GL11.glNewList(base, GL11.GL_COMPILE);
            buildPainted(height, span);
            GL11.glEndList();
            GL11.glNewList(base + 1, GL11.GL_COMPILE);
            buildDark(height, span);
            GL11.glEndList();
            GL11.glNewList(base + 2, GL11.GL_COMPILE);
            buildCabin(height, span);
            GL11.glEndList();
            id = Integer.valueOf(base);
            lists.put(key(height, span), id);
        }

        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(r, g, b);
        GL11.glCallList(id.intValue());
        drawTrolley(height, span, trolleyZ);

        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(DARK);
        GL11.glCallList(id.intValue() + 1);
        drawHook(height, span, trolleyZ, hookH, showHook);

        mc.renderEngine.bindTexture(BOX);
        GL11.glCallList(id.intValue() + 2);
    }

    private static double lerp(double a, double b, double f) {
        return a + (b - a) * f;
    }

    /** Round steel tube (octagonal prism) between two points. */
    private static void tube(Tessellator t, double x1, double y1, double z1,
                             double x2, double y2, double z2, double r) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-6D) return;
        double ax = dx / len, ay = dy / len, az = dz / len;

        double rx = 0.0D, ry = 0.0D, rz = 0.0D;
        if (Math.abs(ay) > 0.9D) rx = 1.0D; else ry = 1.0D;

        double ux = ay * rz - az * ry, uy = az * rx - ax * rz, uz = ax * ry - ay * rx;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;

        double tv = Math.max(0.25D, len * 2.0D);
        for (int i = 0; i < SIDES; i++) {
            double c0 = COS[i], s0 = SIN[i], c1 = COS[i + 1], s1 = SIN[i + 1];
            double o0x = (ux * c0 + vx * s0) * r, o0y = (uy * c0 + vy * s0) * r, o0z = (uz * c0 + vz * s0) * r;
            double o1x = (ux * c1 + vx * s1) * r, o1y = (uy * c1 + vy * s1) * r, o1z = (uz * c1 + vz * s1) * r;
            double cm = Math.cos(Math.PI * 2.0D * (i + 1) / SIDES);
            double sm = Math.sin(Math.PI * 2.0D * (i + 1) / SIDES);
            t.setNormal((float) (ux * cm + vx * sm), (float) (uy * cm + vy * sm), (float) (uz * cm + vz * sm));
            double u0 = (double) i / SIDES, u1 = (double) (i + 1) / SIDES;
            t.addVertexWithUV(x1 + o0x, y1 + o0y, z1 + o0z, u0, 0.0D);
            t.addVertexWithUV(x1 + o1x, y1 + o1y, z1 + o1z, u1, 0.0D);
            t.addVertexWithUV(x2 + o1x, y2 + o1y, z2 + o1z, u1, tv);
            t.addVertexWithUV(x2 + o0x, y2 + o0y, z2 + o0z, u0, tv);
        }
    }

    private static double yBotOf(int height, int span) {
        return height - TileEntityCraneKKS10.kksBridgeDepth(span);
    }

    private static double cabFloor(double yBot) {
        return yBot - CAB_DROP;
    }

    private static double cabZ(int height, int span) {
        return span * 0.5D - TileEntityCraneKKS10.kksTopZ(height) - 1.7D;
    }

    private static void buildPainted(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double gauge = span * 0.5D;
        double depth = TileEntityCraneKKS10.kksBridgeDepth(span);
        double yBot = height - depth;
        double yTop = height;
        int cant = TileEntityCraneKKS10.kksCantilever(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double topZ = TileEntityCraneKKS10.kksTopZ(height);
        double yHead = yBot + depth * HEAD_RISE;

        leg(t, gauge, footX, topZ, yHead, yBot, height, span, true);
        leg(t, -gauge, footX, topZ, yHead, yBot, height, span, false);

        bridge(t, yBot, yTop, depth, gauge, cant);
        cabinHangers(t, height, span, yBot);

        t.draw();
    }

    /** Frame that suspends the operator cab from the bridge bottom chord. */
    private static void cabinHangers(Tessellator t, int height, int span, double yBot) {
        double floor = cabFloor(yBot);
        double cz = cabZ(height, span);
        double yg = yBot + GIRDER_H - 0.08D;
        double cabTop = floor + CAB_HY * 2.0D;
        for (int sz = -1; sz <= 1; sz += 2) {
            double z = cz + sz * (CAB_HZ - 0.1D);
            tube(t, BASE_X, yg, z, CAB_X - CAB_HX + 0.1D, cabTop, z, 0.06D);
            tube(t, BASE_X, yg, z, CAB_X + CAB_HX - 0.1D, cabTop, z, 0.06D);
            tube(t, CAB_X - CAB_HX, floor - 0.1D, z, CAB_X - CAB_HX, cabTop, z, 0.05D);
            tube(t, CAB_X + CAB_HX, floor - 0.1D, z, CAB_X + CAB_HX, cabTop, z, 0.05D);
        }
    }

    private static double colX(double footX, double y, double yHead) {
        return lerp(footX, LEG_TOP_X, (y - LEG_BASE) / (yHead - LEG_BASE));
    }

    private static double colZ(double topZ, double y, double yHead) {
        return lerp(LEG_FOOT_Z, topZ, (y - LEG_BASE) / (yHead - LEG_BASE));
    }

    private static void leg(Tessellator t, double zc, double footX, double topZ, double yHead, double yBot,
                            int height, int span, boolean ladder) {
        int[][] sg = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
        double yg = yBot + GIRDER_H - 0.08D;

        for (int i = 0; i < 4; i++) {
            double bx = sg[i][0] * footX;
            double bz = zc + sg[i][1] * LEG_FOOT_Z;
            double tx = sg[i][0] * LEG_TOP_X;
            double tz = zc + sg[i][1] * topZ;
            tube(t, bx, LEG_BASE, bz, tx, yHead, tz, COL_R);
            LepGeo.box(t, bx, LEG_BASE - 0.04D, bz, 0.36D, 0.05D, 0.36D);
            LepGeo.box(t, bx, LEG_BASE + 0.3D, bz, 0.27D, 0.16D, 0.27D);
            LepGeo.box(t, tx, yHead + 0.02D, tz, 0.27D, 0.1D, 0.27D);
        }

        int levels = Math.max(4, (int) Math.round((yHead - LEG_BASE) / 2.6D));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int lv = 1; lv < levels; lv++) {
                double f = (double) lv / levels;
                double y = lerp(LEG_BASE, yHead, f);
                double x = sx * lerp(footX, LEG_TOP_X, f);
                double hz = lerp(LEG_FOOT_Z, topZ, f);
                tube(t, x, y, zc - hz, x, y, zc + hz, 0.075D);
            }
            for (int lv = 0; lv < levels; lv++) {
                double f1 = (double) lv / levels;
                double f2 = (double) (lv + 1) / levels;
                double y1 = lerp(LEG_BASE, yHead, f1);
                double y2 = lerp(LEG_BASE, yHead, f2);
                double x1 = sx * lerp(footX, LEG_TOP_X, f1);
                double x2 = sx * lerp(footX, LEG_TOP_X, f2);
                double hz1 = lerp(LEG_FOOT_Z, topZ, f1);
                double hz2 = lerp(LEG_FOOT_Z, topZ, f2);
                int d = ((lv + (sx > 0 ? 0 : 1)) & 1) == 0 ? 1 : -1;
                tube(t, x1, y1, zc - d * hz1, x2, y2, zc + d * hz2, 0.06D);
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            double hx = sx * LEG_TOP_X;
            tube(t, hx, yHead - 0.05D, zc - topZ, hx, yHead - 0.05D, zc + topZ, 0.14D);
            LepGeo.box(t, hx, yHead + 0.1D, zc, 0.24D, 0.07D, topZ + 0.3D);
            tube(t, hx, yHead - 0.05D, zc, sx * BASE_X, yg, zc, 0.1D);
        }
        tube(t, -LEG_TOP_X, yg, zc, LEG_TOP_X, yg, zc, 0.16D);

        if (ladder) {
            ladderAndDeck(t, zc, footX, topZ, yHead, yBot, height, span);
        }
    }

    private static void ladderAndDeck(Tessellator t, double zc, double footX, double topZ, double yHead, double yBot,
                                      int height, int span) {
        double yLand = cabFloor(yBot);
        double offset = 0.30D;
        double halfW = 0.27D;

        double xB = colX(footX, LEG_BASE, yHead) + offset;
        double xL = colX(footX, yLand, yHead) + offset;
        double climbH = yLand - LEG_BASE;

        tube(t, xB, LEG_BASE, zc - halfW, xL, yLand, zc - halfW, 0.045D);
        tube(t, xB, LEG_BASE, zc + halfW, xL, yLand, zc + halfW, 0.045D);

        for (double y = LEG_BASE + 0.35D; y <= yLand - 0.05D; y += 0.38D) {
            double lx = lerp(xB, xL, (y - LEG_BASE) / climbH);
            LepGeo.beam(t, lx, y, zc - halfW, lx, y, zc + halfW, 0.04D);
            if (((int) Math.round((y - LEG_BASE) / 0.38D)) % 4 == 0) {
                double cx = colX(footX, y, yHead);
                LepGeo.beam(t, cx, y, zc - halfW, lx, y, zc - halfW, 0.045D);
                LepGeo.beam(t, cx, y, zc + halfW, lx, y, zc + halfW, 0.045D);
            }
        }

        double cageStart = Math.min(LEG_BASE + 2.2D, LEG_BASE + climbH * 0.3D);
        double cageEnd = yLand + 1.0D;
        double cageD = 0.62D;
        double cageHz = 0.42D;
        for (double y = cageStart; y <= cageEnd; y += 0.8D) {
            double lx = lerp(xB, xL, Math.min(1.0D, (y - LEG_BASE) / climbH));
            tube(t, lx, y, zc - cageHz, lx + cageD, y, zc - cageHz, 0.03D);
            tube(t, lx + cageD, y, zc - cageHz, lx + cageD, y, zc + cageHz, 0.03D);
            tube(t, lx + cageD, y, zc + cageHz, lx, y, zc + cageHz, 0.03D);
        }
        double fs = (cageStart - LEG_BASE) / climbH;
        double lxS = lerp(xB, xL, fs);
        double slope = (xL - xB) / climbH;
        double lxE = xL + slope * 1.0D;
        for (int k = -1; k <= 1; k++) {
            tube(t, lxS + cageD, cageStart, zc + k * cageHz, lxE + cageD, cageEnd, zc + k * cageHz, 0.03D);
        }

        double cabZ = cabZ(height, span);
        double dxMin = CAB_X - CAB_HX - 0.2D;
        double dxMax = CAB_X + CAB_HX + 0.2D;
        double dz0 = cabZ + CAB_HZ;
        double dz1 = zc - 0.45D;
        if (dz1 - dz0 < 0.5D) dz1 = dz0 + 0.5D;
        double dcx = (dxMin + dxMax) * 0.5D;
        double dcz = (dz0 + dz1) * 0.5D;
        LepGeo.box(t, dcx, yLand - 0.03D, dcz, (dxMax - dxMin) * 0.5D, 0.035D, (dz1 - dz0) * 0.5D);
        for (double z : new double[] { dz0, dz1 }) {
            LepGeo.beam(t, dxMin, yLand - 0.08D, z, dxMax, yLand - 0.08D, z, 0.07D);
        }
        for (double x : new double[] { dxMin, dxMax }) {
            LepGeo.beam(t, x, yLand - 0.08D, dz0, x, yLand - 0.08D, dz1, 0.07D);
        }

        double top = yLand + 1.05D;
        double mid = yLand + 0.52D;
        for (double x : new double[] { dxMin, dxMax }) {
            LepGeo.beam(t, x, top, dz0, x, top, dz1, 0.05D);
            LepGeo.beam(t, x, mid, dz0, x, mid, dz1, 0.04D);
            for (double z = dz0 + 0.2D; z <= dz1 + 0.01D; z += Math.max(0.7D, (dz1 - dz0) / 3.0D)) {
                LepGeo.beam(t, x, yLand, z, x, top, z, 0.045D);
            }
            LepGeo.beam(t, x, yLand, dz1, x, top, dz1, 0.045D);
        }
        double hatchLo = xL - 0.45D;
        double hatchHi = xL + cageD + 0.35D;
        if (hatchLo > dxMin) {
            LepGeo.beam(t, dxMin, top, dz1, hatchLo, top, dz1, 0.05D);
            LepGeo.beam(t, dxMin, mid, dz1, hatchLo, mid, dz1, 0.04D);
        }
        if (hatchHi < dxMax) {
            LepGeo.beam(t, hatchHi, top, dz1, dxMax, top, dz1, 0.05D);
            LepGeo.beam(t, hatchHi, mid, dz1, dxMax, mid, dz1, 0.04D);
        }
        double colAtLand = colX(footX, yLand, yHead);
        tube(t, colAtLand, yLand - 0.1D, zc - colZ(topZ, yLand, yHead), dcx, yLand - 0.08D, dz1, 0.055D);
        tube(t, dxMax, yLand - 0.08D, dz1 - 0.2D, colAtLand + 0.2D, yLand - 1.6D, zc - colZ(topZ, yLand - 1.6D, yHead), 0.05D);
    }

    private static void bridge(Tessellator t, double yBot, double yTop, double depth, double gauge, int cant) {
        double yg = yBot + GIRDER_H - 0.08D;
        double yt = yTop - 0.95D;
        double zEnd = gauge + cant;

        int n = Math.max(6, (int) Math.round(2.0D * zEnd / (depth * 0.85D)));
        if ((n & 1) == 1) n++;
        double step = 2.0D * zEnd / n;

        for (int p = -1; p <= 1; p += 2) {
            tube(t, p * BASE_X, yg, -zEnd, p * BASE_X, yg, zEnd, 0.14D);
        }
        tube(t, 0.0D, yt, -zEnd, 0.0D, yt, zEnd, 0.15D);

        for (int i = 0; i <= n; i++) {
            double z = -zEnd + i * step;
            LepGeo.beam(t, -BASE_X, yg, z, BASE_X, yg, z, 0.11D);
            LepGeo.beam(t, 0.0D, yg, z, 0.0D, yBot, z, 0.08D);
        }

        for (int p = -1; p <= 1; p += 2) {
            double bx = p * BASE_X;
            for (int i = 0; i < n; i++) {
                double za = -zEnd + i * step;
                double zb = za + step;
                if ((i & 1) == 0) {
                    tube(t, bx, yg, za, 0.0D, yt, zb, 0.05D);
                } else {
                    tube(t, 0.0D, yt, za, bx, yg, zb, 0.05D);
                }
            }
        }
        for (int i = 0; i <= n; i += 2) {
            double z = -zEnd + i * step;
            LepGeo.beam(t, -BASE_X, yg, z, 0.0D, yt, z, 0.085D);
            LepGeo.beam(t, BASE_X, yg, z, 0.0D, yt, z, 0.085D);
        }

        track(t, yBot, zEnd - 0.25D);

        double walkY = yt + 0.1D;
        LepGeo.box(t, 0.0D, walkY, 0.0D, 0.5D, 0.03D, zEnd);
        double post = Math.min(yTop, walkY + 0.9D);
        int posts = Math.max(3, (int) Math.round(2.0D * zEnd / 2.4D));
        double pstep = 2.0D * zEnd / posts;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int i = 0; i <= posts; i++) {
                double z = -zEnd + i * pstep;
                LepGeo.beam(t, sx * 0.5D, walkY, z, sx * 0.5D, post, z, 0.045D);
            }
            LepGeo.beam(t, sx * 0.5D, post, -zEnd, sx * 0.5D, post, zEnd, 0.05D);
            LepGeo.beam(t, sx * 0.5D, (walkY + post) * 0.5D, -zEnd, sx * 0.5D, (walkY + post) * 0.5D, zEnd, 0.04D);
        }

        for (int e = -1; e <= 1; e += 2) {
            double zi = e * zEnd;
            double zo = e * (zEnd + 1.1D);
            double pw = BASE_X + 0.55D;
            double py = yBot + 0.05D;
            LepGeo.box(t, 0.0D, py, (zi + zo) * 0.5D, pw, 0.035D, 0.55D);
            for (int sx = -1; sx <= 1; sx += 2) {
                LepGeo.beam(t, sx * pw, py, zi, sx * pw, py + 1.0D, zi, 0.045D);
                LepGeo.beam(t, sx * pw, py, zo, sx * pw, py + 1.0D, zo, 0.045D);
                LepGeo.beam(t, sx * pw, py + 1.0D, zi, sx * pw, py + 1.0D, zo, 0.05D);
                LepGeo.beam(t, sx * pw, py + 0.5D, zi, sx * pw, py + 0.5D, zo, 0.04D);
                tube(t, sx * BASE_X, yg, zi, sx * pw, py, zo, 0.05D);
            }
            LepGeo.beam(t, -pw, py + 1.0D, zo, pw, py + 1.0D, zo, 0.05D);
            LepGeo.beam(t, -pw, py + 0.5D, zo, pw, py + 0.5D, zo, 0.04D);
            LepGeo.box(t, 0.0D, yBot + 0.3D, zo + e * 0.2D, 0.4D, 0.22D, 0.12D);
        }
    }

    private static void track(Tessellator t, double yBot, double half) {
        double yTopFlange = yBot - 0.03D;
        double yBottomFlange = yBot - TRACK_DROP + 0.04D;
        double webTop = yBot - 0.07D;
        double webBottom = yBot - TRACK_DROP + 0.08D;
        LepGeo.box(t, 0.0D, yTopFlange, 0.0D, TRACK_FLANGE_HALF, 0.04D, half);
        LepGeo.box(t, 0.0D, (webTop + webBottom) * 0.5D, 0.0D, 0.05D, (webTop - webBottom) * 0.5D, half);
        LepGeo.box(t, 0.0D, yBottomFlange, 0.0D, TRACK_FLANGE_HALF, 0.04D, half);
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.box(t, 0.0D, yBot - TRACK_DROP * 0.5D, e * (half + 0.08D), 0.36D, 0.22D, 0.08D);
        }
    }

    private static void buildDark(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double footX = TileEntityCraneKKS10.kksFootX(height);

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                bogie(t, sx * footX, sz * gauge, sx);
            }
        }
        t.draw();
    }

    private static void bogie(Tessellator t, double x, double z, int sx) {
        LepGeo.box(t, x, RAIL_TOP + 0.3D, z, 1.15D, 0.12D, 0.62D);
        double[] wheels = { -0.85D, -0.3D, 0.3D, 0.85D };
        for (double w : wheels) {
            LepGeo.box(t, x + w, RAIL_TOP + 0.17D, z, 0.17D, 0.17D, 0.14D);
        }
        LepGeo.box(t, x, RAIL_TOP + 0.22D, z, 1.0D, 0.05D, 0.05D);
        LepGeo.box(t, x + sx * 1.3D, RAIL_TOP + 0.3D, z, 0.1D, 0.14D, 0.42D);
        LepGeo.box(t, x - sx * 0.5D, RAIL_TOP + 0.55D, z + 0.42D, 0.3D, 0.13D, 0.14D);
    }

    private static void buildCabin(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double depth = TileEntityCraneKKS10.kksBridgeDepth(span);
        double yBot = height - depth;
        double floor = cabFloor(yBot);
        double cz = cabZ(height, span);
        double gauge = span * 0.5D;
        double yHead = yBot + depth * HEAD_RISE;

        LepGeo.box(t, CAB_X, floor + CAB_HY, cz, CAB_HX, CAB_HY, CAB_HZ);
        LepGeo.box(t, CAB_X, floor + CAB_HY * 2.0D + 0.05D, cz, CAB_HX + 0.15D, 0.05D, CAB_HZ + 0.15D);
        LepGeo.box(t, CAB_X + 0.3D, floor + CAB_HY * 2.0D + 0.25D, cz, 0.35D, 0.15D, 0.4D);
        LepGeo.box(t, CAB_X, floor - 0.06D, cz, CAB_HX + 0.05D, 0.06D, CAB_HZ + 0.05D);

        double cabinetX = LEG_TOP_X + 0.65D;
        LepGeo.box(t, cabinetX, yHead + 0.55D, gauge, 0.35D, 0.45D, 0.55D);
        t.draw();

    }

    private static void drawTrolley(int height, int span, double tz) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double yBot = yBotOf(height, span);
        double yFl = yBot - TRACK_DROP;
        double cheekX = TRACK_FLANGE_HALF + 0.12D;
        for (int p = -1; p <= 1; p += 2) {
            LepGeo.box(t, p * cheekX, yFl - 0.035D, tz, 0.05D, 0.215D, 0.7D);
        }
        LepGeo.box(t, 0.0D, yFl - 0.28D, tz, cheekX + 0.05D, 0.05D, 0.7D);
        LepGeo.box(t, 0.0D, yFl - 0.55D, tz, 0.75D, 0.22D, 0.65D);
        for (int p = -1; p <= 1; p += 2) {
            LepGeo.box(t, p * 1.0D, yFl - 0.45D, tz, 0.17D, 0.13D, 0.4D);
        }
        LepGeo.box(t, 0.0D, yFl - 0.3D, tz - 0.4D, 0.3D, 0.12D, 0.2D);
        t.draw();
    }

    private static void drawHook(int height, int span, double tz, double hookH, boolean showHook) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double yBot = yBotOf(height, span);
        double hookTop = yBot - hookH;
        double yFl = yBot - TRACK_DROP;
        double cableTop = yFl - 0.77D;
        for (int p = -1; p <= 1; p += 2) {
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.box(t, p * 0.28D, yFl + 0.17D, tz + q * 0.38D, 0.1D, 0.1D, 0.1D);
            }
        }
        for (int p = -1; p <= 1; p += 2) {
            LepGeo.beam(t, p * 0.12D, cableTop, tz, p * 0.12D, hookTop, tz, 0.045D);
        }
        if (showHook) {
            LepGeo.box(t, 0.0D, hookTop - 0.3D, tz, 0.24D, 0.3D, 0.24D);
            for (int p = -1; p <= 1; p += 2) {
                LepGeo.box(t, p * 0.12D, hookTop - 0.08D, tz, 0.09D, 0.09D, 0.09D);
            }
            LepGeo.beam(t, 0.0D, hookTop - 0.6D, tz, 0.0D, hookTop - 0.9D, tz, 0.1D);
            LepGeo.box(t, 0.1D, hookTop - 0.97D, tz, 0.16D, 0.05D, 0.07D);
            LepGeo.box(t, 0.2D, hookTop - 0.88D, tz, 0.05D, 0.1D, 0.07D);
        }
        t.draw();
    }
}
