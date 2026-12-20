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
 * 3D model of the KKS-10 gantry crane.
 * <p>
 * Local axes: X is along the rails, Z is across the span (the bridge runs along Z), Y is up.
 * <ul>
 * <li>Legs: two lattice masts per side. Seen ALONG the bridge (Z/Y plane) each mast is wide at the top and narrows to
 * almost a point at the foot. Seen from the END of the bridge (X/Y plane) the two masts of one side form an inverted V
 * ("Lambda"): narrow at the bridge, wide apart at the ends of the running beam.</li>
 * <li>Bridge: triangular lattice prism - ONE top chord on the axis and TWO bottom chords; the last two bays of each
 * cantilever have a top chord that slopes down to the bottom chords. A narrow service gallery runs along the +X side.</li>
 * <li>Triangular portal heads at the top of each leg enclose the bridge.</li>
 * <li>Operator cab hangs under the bridge next to the +Z leg (inside the envelope of the leg head), with a
 * panoramic front with sloped lower and upper glazing, a balcony and a caged ladder + a second ladder up to the gallery.</li>
 * <li>Hoist trolley under the bottom chords with 4 ropes down to a traverse and hook.</li>
 * <li>Cable festoon (garland of loops) under the -Z cantilever.</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public class ModelGantryKKS10 {
    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation BOX = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_box.png");

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;

    /** Half width of the bridge at the level of its two bottom chords. */
    private static final double BASE_X = 1.6D;
    private static final double GIRDER_H = 0.5D;

    private static final double TRACK_FLANGE_HALF = 0.34D;
    private static final double TRACK_DROP = 0.45D;

    /** Half length (along Z) of the leg at the foot: the leg narrows to almost a point at the bottom. */
    private static final double LEG_FOOT_Z = 0.6D;
    /** Half width (along X) of the leg pair at the head: the two masts meet just outside the bridge. */
    private static final double LEG_TOP_X = BASE_X + 0.55D;
    private static final double COL_R = 0.19D;
    private static final double LEG_BASE = RAIL_TOP + 0.5D;

    private static final double GALLERY_W = 0.9D;

    private static final double CAB_HX = 0.95D;
    private static final double CAB_HY = 1.05D;
    private static final double CAB_HZ = 1.15D;
    /** The cab hangs under the bridge, slightly to the +X side, inside the Lambda of the leg. */
    private static final double CAB_X = BASE_X + 0.55D;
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

    // ------------------------------------------------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------------------------------------------------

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

    /** Quad whose winding is flipped if needed so that it faces the direction (ox, oy, oz). */
    private static void quad(Tessellator t, double[] a, double[] b, double[] c, double[] d,
                             double ox, double oy, double oz) {
        double e1x = b[0] - a[0], e1y = b[1] - a[1], e1z = b[2] - a[2];
        double e2x = c[0] - a[0], e2y = c[1] - a[1], e2z = c[2] - a[2];
        double nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1.0E-9D) return;
        nx /= nl; ny /= nl; nz /= nl;
        if (nx * ox + ny * oy + nz * oz < 0.0D) {
            double[] tmp = b; b = d; d = tmp;
            nx = -nx; ny = -ny; nz = -nz;
        }
        t.setNormal((float) nx, (float) ny, (float) nz);
        t.addVertexWithUV(a[0], a[1], a[2], 0.0D, 0.0D);
        t.addVertexWithUV(b[0], b[1], b[2], 1.0D, 0.0D);
        t.addVertexWithUV(c[0], c[1], c[2], 1.0D, 1.0D);
        t.addVertexWithUV(d[0], d[1], d[2], 0.0D, 1.0D);
    }

    /** Convex prism: polygon yz[i] = {y, z}, extruded along X from x0 to x1. */
    private static void prismX(Tessellator t, double x0, double x1, double[][] yz) {
        int n = yz.length;
        double cy = 0.0D, cz = 0.0D;
        for (int i = 0; i < n; i++) {
            cy += yz[i][0];
            cz += yz[i][1];
        }
        cy /= n;
        cz /= n;
        for (int i = 0; i < n; i++) {
            double[] p = yz[i];
            double[] q = yz[(i + 1) % n];
            double[] a = { x0, p[0], p[1] };
            double[] b = { x1, p[0], p[1] };
            double[] c = { x1, q[0], q[1] };
            double[] d = { x0, q[0], q[1] };
            quad(t, a, b, c, d, 0.0D, (p[0] + q[0]) * 0.5D - cy, (p[1] + q[1]) * 0.5D - cz);
        }
        for (int i = 1; i < n - 1; i++) {
            double[] a0 = { x0, yz[0][0], yz[0][1] };
            double[] a1 = { x0, yz[i][0], yz[i][1] };
            double[] a2 = { x0, yz[i + 1][0], yz[i + 1][1] };
            quad(t, a0, a1, a2, a2, -1.0D, 0.0D, 0.0D);
            double[] b0 = { x1, yz[0][0], yz[0][1] };
            double[] b1 = { x1, yz[i][0], yz[i][1] };
            double[] b2 = { x1, yz[i + 1][0], yz[i + 1][1] };
            quad(t, b0, b1, b2, b2, 1.0D, 0.0D, 0.0D);
        }
    }

    /** Thin glass pane laid over one side face (edge p -> q of the cab profile), pushed slightly outwards. */
    private static void glassFace(Tessellator t, double x0, double x1, double[] p, double[] q, double cy, double cz) {
        double dy = q[0] - p[0], dz = q[1] - p[1];
        double len = Math.sqrt(dy * dy + dz * dz);
        double ny = dz / len, nz = -dy / len;
        double my = (p[0] + q[0]) * 0.5D - cy, mz = (p[1] + q[1]) * 0.5D - cz;
        if (ny * my + nz * mz < 0.0D) {
            ny = -ny;
            nz = -nz;
        }
        double off = 0.02D;
        double sy = dy * 0.08D, sz = dz * 0.08D;
        double py = p[0] + sy + ny * off, pz = p[1] + sz + nz * off;
        double qy = q[0] - sy + ny * off, qz = q[1] - sz + nz * off;
        double[] a = { x0, py, pz };
        double[] b = { x1, py, pz };
        double[] c = { x1, qy, qz };
        double[] d = { x0, qy, qz };
        quad(t, a, b, c, d, 0.0D, ny, nz);
    }

    private static double yBotOf(int height, int span) {
        return height - TileEntityCraneKKS10.kksBridgeDepth(span);
    }

    private static double yGirderOf(int height, int span) {
        return yBotOf(height, span) + GIRDER_H - 0.08D;
    }

    private static double cabFloor(double yBot) {
        return yBot - CAB_DROP;
    }

    private static double cabZ(int height, int span) {
        return span * 0.5D - TileEntityCraneKKS10.kksTopZ(height) - 1.7D;
    }

    /** Number of bays of the bridge (even), so that the last two bays form the sloped tip. */
    private static int baysOf(double zEnd, double sectionH) {
        int n = (int) Math.round(2.0D * zEnd / (sectionH * 0.62D));
        if ((n & 1) == 1) n++;
        return Math.max(8, n);
    }

    private static double apexY(double z, double zFlat, double zEnd, double yA, double yTip) {
        double a = Math.abs(z);
        if (a <= zFlat + 1.0E-6D) return yA;
        return lerp(yA, yTip, (a - zFlat) / (zEnd - zFlat));
    }

    // ------------------------------------------------------------------------------------------------------------
    // painted steel
    // ------------------------------------------------------------------------------------------------------------

    private static void buildPainted(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        double gauge = span * 0.5D;
        double yBot = yBotOf(height, span);
        double yg = yGirderOf(height, span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double topZ = TileEntityCraneKKS10.kksTopZ(height);
        double yHead = yg - 0.05D;

        leg(t, gauge, footX, topZ, yHead, yBot, height, span, true);
        leg(t, -gauge, footX, topZ, yHead, yBot, height, span, false);

        bridge(t, height, span);
        cabinHangers(t, height, span, yBot);

        t.draw();
    }

    /** Struts that suspend the operator cab from the bottom chord of the bridge. */
    private static void cabinHangers(Tessellator t, int height, int span, double yBot) {
        double floor = cabFloor(yBot);
        double cz = cabZ(height, span);
        double yg = yBot + GIRDER_H - 0.08D;
        double cabTop = floor + CAB_HY * 2.0D + 0.1D;
        for (int sz = -1; sz <= 1; sz += 2) {
            double z = cz + sz * (CAB_HZ - 0.12D);
            for (int sx = -1; sx <= 1; sx += 2) {
                double x = CAB_X + sx * (CAB_HX - 0.12D);
                tube(t, x, cabTop, z, BASE_X, yg, z, 0.055D);
            }
        }
        // rear and front cross ties between the hangers
        for (int sz = -1; sz <= 1; sz += 2) {
            double z = cz + sz * (CAB_HZ - 0.12D);
            tube(t, CAB_X - CAB_HX + 0.12D, cabTop, z, CAB_X + CAB_HX - 0.12D, cabTop, z, 0.05D);
        }
    }

    private static double colX(double footX, double y, double yHead) {
        return lerp(footX, LEG_TOP_X, (y - LEG_BASE) / (yHead - LEG_BASE));
    }

    private static double colZ(double topZ, double y, double yHead) {
        return lerp(LEG_FOOT_Z, topZ, (y - LEG_BASE) / (yHead - LEG_BASE));
    }

    private static int levelsOf(double yHead) {
        return Math.max(4, (int) Math.round((yHead - LEG_BASE) / 2.4D));
    }

    /**
     * One leg (two inclined lattice masts). Corner chords run from the feet (x = +-footX, narrow in Z) to the head
     * (x = +-LEG_TOP_X, wide in Z). The lattice is in the Z/Y planes of the two masts.
     */
    private static void leg(Tessellator t, double zc, double footX, double topZ, double yHead, double yBot,
                            int height, int span, boolean ladder) {
        int[][] sg = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };

        for (int i = 0; i < 4; i++) {
            double bx = sg[i][0] * footX;
            double bz = zc + sg[i][1] * LEG_FOOT_Z;
            double tx = sg[i][0] * LEG_TOP_X;
            double tz = zc + sg[i][1] * topZ;
            tube(t, bx, LEG_BASE, bz, tx, yHead, tz, COL_R);
            LepGeo.box(t, bx, LEG_BASE - 0.04D, bz, 0.36D, 0.05D, 0.36D);
            LepGeo.box(t, bx, LEG_BASE + 0.3D, bz, 0.27D, 0.16D, 0.27D);
        }

        int levels = levelsOf(yHead);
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

        headFrame(t, zc, topZ, yHead, height + 0.05D);
        footTie(t, zc, footX);

        if (ladder) {
            ladderAndDeck(t, zc, footX, topZ, yHead, yBot, height, span);
        }
    }

    /**
     * Triangular portal at the top of the leg. The two masts end in its bottom corners, the bridge passes through it;
     * three portal frames (at the head corners and in the middle) are tied together lengthwise.
     */
    private static void headFrame(Tessellator t, double zc, double topZ, double yLow, double yPeak) {
        double[] zs = { zc - topZ, zc, zc + topZ };
        for (int k = 0; k < 3; k++) {
            double z = zs[k];
            tube(t, -LEG_TOP_X, yLow, z, LEG_TOP_X, yLow, z, 0.14D);
            for (int sx = -1; sx <= 1; sx += 2) {
                tube(t, sx * LEG_TOP_X, yLow, z, 0.0D, yPeak, z, 0.08D);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            tube(t, sx * LEG_TOP_X, yLow, zc - topZ, sx * LEG_TOP_X, yLow, zc + topZ, 0.12D);
            for (int k = 0; k < 2; k++) {
                if (((k + (sx > 0 ? 0 : 1)) & 1) == 0) {
                    tube(t, sx * LEG_TOP_X, yLow, zs[k], 0.0D, yPeak, zs[k + 1], 0.055D);
                } else {
                    tube(t, 0.0D, yPeak, zs[k], sx * LEG_TOP_X, yLow, zs[k + 1], 0.055D);
                }
            }
        }
        tube(t, 0.0D, yPeak, zc - topZ, 0.0D, yPeak, zc + topZ, 0.1D);
        LepGeo.box(t, 0.0D, yPeak + 0.06D, zc, 0.16D, 0.05D, topZ + 0.25D);
    }

    /** Flat lattice beam along the rail that ties the two feet of a leg together (the running beam). */
    private static void footTie(Tessellator t, double zc, double footX) {
        double y = LEG_BASE + 0.12D;
        double hw = 0.38D;
        tube(t, -footX, y, zc - hw, footX, y, zc - hw, 0.08D);
        tube(t, -footX, y, zc + hw, footX, y, zc + hw, 0.08D);
        int n = Math.max(6, (int) Math.round(2.0D * footX / 0.9D));
        double step = 2.0D * footX / n;
        for (int i = 0; i < n; i++) {
            double xa = -footX + i * step;
            double xb = xa + step;
            if ((i & 1) == 0) {
                tube(t, xa, y, zc - hw, xb, y, zc + hw, 0.05D);
            } else {
                tube(t, xa, y, zc + hw, xb, y, zc - hw, 0.05D);
            }
        }
    }

    /** Caged ladder up the outer face of the +X mast, the cab balcony, and a second ladder up to the bridge gallery. */
    private static void ladderAndDeck(Tessellator t, double zc, double footX, double topZ, double yHead, double yBot,
                                      int height, int span) {
        double yLand = cabFloor(yBot);
        double yg = yBot + GIRDER_H - 0.08D;
        double offset = 0.30D;
        double halfW = 0.27D;

        double xB = colX(footX, LEG_BASE, yHead) + offset;
        double xL = colX(footX, yLand, yHead) + offset;
        double climbH = yLand - LEG_BASE;
        double slope = (xL - xB) / climbH;
        double xRT = xL + slope * 1.0D;

        tube(t, xB, LEG_BASE, zc - halfW, xRT, yLand + 1.0D, zc - halfW, 0.045D);
        tube(t, xB, LEG_BASE, zc + halfW, xRT, yLand + 1.0D, zc + halfW, 0.045D);

        for (double y = LEG_BASE + 0.35D; y <= yLand - 0.05D; y += 0.38D) {
            double lx = lerp(xB, xL, (y - LEG_BASE) / climbH);
            LepGeo.beam(t, lx, y, zc - halfW, lx, y, zc + halfW, 0.04D);
        }
        // stand-offs to the lattice, at the levels where the mast has horizontal members
        int levels = levelsOf(yHead);
        for (int lv = 1; lv < levels; lv++) {
            double y = lerp(LEG_BASE, yHead, (double) lv / levels);
            if (y > yLand - 0.3D) break;
            double lx = lerp(xB, xL, (y - LEG_BASE) / climbH);
            double cx = colX(footX, y, yHead);
            LepGeo.beam(t, cx, y, zc - halfW, lx, y, zc - halfW, 0.045D);
            LepGeo.beam(t, cx, y, zc + halfW, lx, y, zc + halfW, 0.045D);
        }

        // safety cage
        double cageStart = Math.min(LEG_BASE + 2.2D, LEG_BASE + climbH * 0.3D);
        double cageEnd = yLand + 1.0D;
        double cageD = 0.62D;
        double cageHz = 0.42D;
        for (double y = cageStart; y <= cageEnd; y += 0.8D) {
            double lx = lerp(xB, xL, Math.min(1.0D, (y - LEG_BASE) / climbH));
            if (y > yLand) lx = xL + slope * (y - yLand);
            tube(t, lx, y, zc - cageHz, lx + cageD, y, zc - cageHz, 0.03D);
            tube(t, lx + cageD, y, zc - cageHz, lx + cageD, y, zc + cageHz, 0.03D);
            tube(t, lx + cageD, y, zc + cageHz, lx, y, zc + cageHz, 0.03D);
        }
        double fs = (cageStart - LEG_BASE) / climbH;
        double lxS = lerp(xB, xL, fs);
        for (int k = -1; k <= 1; k++) {
            tube(t, lxS + cageD, cageStart, zc + k * cageHz, xRT + cageD, cageEnd, zc + k * cageHz, 0.03D);
        }

        // balcony around the cab and the leg
        double cz = cabZ(height, span);
        double dxMin = CAB_X - CAB_HX - 0.2D;
        double dxMax = Math.max(CAB_X + CAB_HX + 0.2D, xL + cageD + 0.4D);
        double dz0 = cz + CAB_HZ;
        double dz1 = zc + 0.8D;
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
            for (int k = 0; k <= 3; k++) {
                double z = dz0 + k * (dz1 - dz0) / 3.0D;
                LepGeo.beam(t, x, yLand, z, x, top, z, 0.045D);
            }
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
        // struts under the balcony back to the mast
        double colAtLow = colX(footX, yLand - 1.6D, yHead);
        double colZLow = colZ(topZ, yLand - 1.6D, yHead);
        tube(t, colAtLow, yLand - 1.6D, zc - colZLow, dxMin + 0.2D, yLand - 0.08D, dz0, 0.05D);
        tube(t, colAtLow, yLand - 1.6D, zc - colZLow, dxMax - 0.2D, yLand - 0.08D, dz0, 0.05D);

        // second ladder: from the balcony up to the bridge gallery
        double ux = BASE_X + GALLERY_W + 0.12D;
        double uz = zc - 0.9D;
        double yUpTop = yg + 1.1D;
        tube(t, ux, yLand, uz - 0.25D, ux, yUpTop, uz - 0.25D, 0.04D);
        tube(t, ux, yLand, uz + 0.25D, ux, yUpTop, uz + 0.25D, 0.04D);
        for (double y = yLand + 0.35D; y <= yUpTop - 0.1D; y += 0.36D) {
            LepGeo.beam(t, ux, y, uz - 0.25D, ux, y, uz + 0.25D, 0.035D);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // bridge
    // ------------------------------------------------------------------------------------------------------------

    private static void bridge(Tessellator t, int height, int span) {
        double depth = TileEntityCraneKKS10.kksBridgeDepth(span);
        double yBot = height - depth;
        double yg = yBot + GIRDER_H - 0.08D;
        double yA = height - 0.15D;
        double hs = yA - yg;
        double gauge = span * 0.5D;
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);

        int n = baysOf(zEnd, hs);
        double step = 2.0D * zEnd / n;
        double zFlat = zEnd - 2.0D * step;
        double yTip = yg + 0.3D;

        // chords: two bottom chords, one top chord on the axis, the top chord slopes down over the last two bays
        for (int p = -1; p <= 1; p += 2) {
            tube(t, p * BASE_X, yg, -zEnd, p * BASE_X, yg, zEnd, 0.14D);
        }
        tube(t, 0.0D, yA, -zFlat, 0.0D, yA, zFlat, 0.16D);
        for (int e = -1; e <= 1; e += 2) {
            tube(t, 0.0D, yA, e * zFlat, 0.0D, yTip, e * zEnd, 0.14D);
        }

        // transverse frames: bottom tie, hanger for the trolley track, two slanted posts to the apex
        for (int i = 0; i <= n; i++) {
            double z = -zEnd + i * step;
            double ya = apexY(z, zFlat, zEnd, yA, yTip);
            LepGeo.beam(t, -BASE_X, yg, z, BASE_X, yg, z, 0.11D);
            LepGeo.beam(t, 0.0D, yg, z, 0.0D, yBot, z, 0.08D);
            for (int p = -1; p <= 1; p += 2) {
                tube(t, p * BASE_X, yg, z, 0.0D, ya, z, 0.06D);
            }
        }

        // diagonals of the two slanted side walls (Warren pattern) and horizontal bracing of the bottom plane
        for (int i = 0; i < n; i++) {
            double za = -zEnd + i * step;
            double zb = za + step;
            double ya = apexY(za, zFlat, zEnd, yA, yTip);
            double yb = apexY(zb, zFlat, zEnd, yA, yTip);
            for (int p = -1; p <= 1; p += 2) {
                if ((i & 1) == 0) {
                    tube(t, p * BASE_X, yg, za, 0.0D, yb, zb, 0.05D);
                } else {
                    tube(t, 0.0D, ya, za, p * BASE_X, yg, zb, 0.05D);
                }
            }
            if ((i & 1) == 0) {
                tube(t, -BASE_X, yg, za, BASE_X, yg, zb, 0.04D);
            } else {
                tube(t, BASE_X, yg, za, -BASE_X, yg, zb, 0.04D);
            }
        }

        track(t, yBot, zEnd - 0.25D);
        gallery(t, yg, gauge, zFlat);
        endPlatforms(t, yBot, yg, zEnd);
    }

    /** Narrow service gallery with a handrail along the +X side of the bridge (the cab side). */
    private static void gallery(Tessellator t, double yg, double gauge, double zFlat) {
        double gx0 = BASE_X;
        double gx1 = BASE_X + GALLERY_W;
        double gy = yg + 0.03D;
        double gz = zFlat - 0.5D;
        LepGeo.box(t, (gx0 + gx1) * 0.5D, gy, 0.0D, GALLERY_W * 0.5D, 0.03D, gz);

        double railTop = gy + 1.05D;
        double railMid = gy + 0.55D;
        double uz = gauge - 0.9D;
        double gap = 0.55D;

        int posts = Math.max(4, (int) Math.round(2.0D * gz / 2.0D));
        double pstep = 2.0D * gz / posts;
        for (int i = 0; i <= posts; i++) {
            double z = -gz + i * pstep;
            if (Math.abs(z - uz) < gap) continue;
            LepGeo.beam(t, gx1, gy, z, gx1, railTop, z, 0.045D);
            // brace under the floor
            tube(t, gx1, gy, z, BASE_X, yg - 0.35D, z, 0.04D);
        }
        double[][] runs = { { -gz, uz - gap }, { uz + gap, gz } };
        for (double[] run : runs) {
            LepGeo.beam(t, gx1, railTop, run[0], gx1, railTop, run[1], 0.05D);
            LepGeo.beam(t, gx1, railMid, run[0], gx1, railMid, run[1], 0.04D);
        }
        // posts at the opening
        LepGeo.beam(t, gx1, gy, uz - gap, gx1, railTop, uz - gap, 0.045D);
        LepGeo.beam(t, gx1, gy, uz + gap, gx1, railTop, uz + gap, 0.045D);
    }

    /** Railed platforms with buffers at both ends of the bridge. */
    private static void endPlatforms(Tessellator t, double yBot, double yg, double zEnd) {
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

    /** I-beam monorail hanging under the bridge on which the hoist trolley runs. */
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

    // ------------------------------------------------------------------------------------------------------------
    // dark parts: bogies, cab glass, cable festoon
    // ------------------------------------------------------------------------------------------------------------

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

        double yBot = yBotOf(height, span);
        double floor = cabFloor(yBot);
        double cz = cabZ(height, span);
        double[][] prof = cabProfile(floor, cz);
        double cy = 0.0D, ccz = 0.0D;
        for (double[] p : prof) {
            cy += p[0];
            ccz += p[1];
        }
        cy /= prof.length;
        ccz /= prof.length;
        double gx0 = CAB_X - CAB_HX + 0.12D;
        double gx1 = CAB_X + CAB_HX - 0.12D;
        // panoramic front: lower sloped pane, vertical pane, upper sloped pane
        glassFace(t, gx0, gx1, prof[1], prof[2], cy, ccz);
        glassFace(t, gx0, gx1, prof[2], prof[3], cy, ccz);
        glassFace(t, gx0, gx1, prof[3], prof[4], cy, ccz);
        // side windows
        LepGeo.box(t, CAB_X - CAB_HX - 0.02D, floor + 1.35D, cz - 0.15D, 0.03D, 0.4D, 0.6D);
        LepGeo.box(t, CAB_X + CAB_HX + 0.02D, floor + 1.35D, cz - 0.15D, 0.03D, 0.4D, 0.6D);

        festoon(t, height, span);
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

    /** Flexible power cable hung in a row of loops under the -Z cantilever. */
    private static void festoon(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yg = yGirderOf(height, span);
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);
        double x = -(BASE_X + 0.15D);
        double yw = yg - 0.32D;
        double z0 = -(gauge + 0.9D);
        double z1 = -(zEnd - 1.0D);
        if (Math.abs(z1 - z0) < 2.0D) return;

        tube(t, x, yw, z0, x, yw, z1, 0.03D);
        int loops = Math.max(3, (int) Math.floor(Math.abs(z1 - z0) / 0.85D));
        double w = (z1 - z0) / loops;
        for (int i = 0; i < loops; i++) {
            double za = z0 + i * w;
            double drop = 1.1D + 0.12D * (i % 3);
            LepGeo.box(t, x, yw + 0.04D, za, 0.05D, 0.05D, 0.04D);
            double py = yw, pz = za;
            for (int s = 1; s <= 8; s++) {
                double f = s / 8.0D;
                double zz = za + w * f;
                double yy = yw - drop * Math.pow(Math.sin(Math.PI * f), 0.6D);
                tube(t, x, py, pz, x, yy, zz, 0.035D);
                py = yy;
                pz = zz;
            }
        }
        LepGeo.box(t, x, yw + 0.04D, z1, 0.05D, 0.05D, 0.04D);
        // feed cable running back along the bridge to the head of the +Z leg is omitted on purpose: keeps the bridge clean
    }

    // ------------------------------------------------------------------------------------------------------------
    // cab (BOX texture)
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Side profile (y, z) of the cab: steel body at the back (+Z, towards the leg), panoramic glass front (-Z, towards
     * the middle of the span) with a sloped lower and a sloped upper pane.
     */
    private static double[][] cabProfile(double floor, double cz) {
        return new double[][] {
            { floor, cz + CAB_HZ },
            { floor, cz - CAB_HZ * 0.72D },
            { floor + 0.85D, cz - CAB_HZ },
            { floor + 1.55D, cz - CAB_HZ },
            { floor + CAB_HY * 2.0D, cz - CAB_HZ * 0.78D },
            { floor + CAB_HY * 2.0D, cz + CAB_HZ }
        };
    }

    private static void buildCabin(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double yBot = yBotOf(height, span);
        double floor = cabFloor(yBot);
        double cz = cabZ(height, span);
        double gauge = span * 0.5D;
        double yg = yGirderOf(height, span);

        prismX(t, CAB_X - CAB_HX, CAB_X + CAB_HX, cabProfile(floor, cz));
        // roof with a visor over the glass, roof unit, floor plate
        LepGeo.box(t, CAB_X, floor + CAB_HY * 2.0D + 0.05D, cz - 0.15D, CAB_HX + 0.12D, 0.05D, CAB_HZ + 0.3D);
        LepGeo.box(t, CAB_X + 0.3D, floor + CAB_HY * 2.0D + 0.25D, cz + 0.3D, 0.35D, 0.15D, 0.4D);
        LepGeo.box(t, CAB_X, floor - 0.06D, cz, CAB_HX + 0.05D, 0.06D, CAB_HZ + 0.05D);

        // electrical cabinet standing on the gallery between the leg head and the cantilever tip
        double depth = TileEntityCraneKKS10.kksBridgeDepth(span);
        double topZ = TileEntityCraneKKS10.kksTopZ(height);
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);
        double hs = (height - 0.15D) - yg;
        double zFlat = zEnd - 2.0D * (2.0D * zEnd / baysOf(zEnd, hs));
        double cabZc = (gauge + topZ + zFlat) * 0.5D;
        LepGeo.box(t, BASE_X + GALLERY_W * 0.5D, yg + 0.06D + 0.45D, cabZc, 0.32D, 0.45D, 0.5D);
        t.draw();
    }

    // ------------------------------------------------------------------------------------------------------------
    // trolley, ropes, hook
    // ------------------------------------------------------------------------------------------------------------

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

    /** Four ropes from the trolley drum down to the traverse, then the hook block. */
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
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.beam(t, p * 0.14D, cableTop, tz + q * 0.45D, p * 0.14D, hookTop, tz + q * 0.45D, 0.04D);
            }
        }
        if (showHook) {
            // traverse (cross-head with sheaves) and the hook block below it
            LepGeo.box(t, 0.0D, hookTop - 0.04D, tz, 0.26D, 0.07D, 0.62D);
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.box(t, 0.0D, hookTop - 0.12D, tz + q * 0.45D, 0.2D, 0.1D, 0.1D);
            }
            LepGeo.box(t, 0.0D, hookTop - 0.4D, tz, 0.2D, 0.22D, 0.2D);
            LepGeo.beam(t, 0.0D, hookTop - 0.62D, tz, 0.0D, hookTop - 0.92D, tz, 0.1D);
            LepGeo.box(t, 0.1D, hookTop - 0.99D, tz, 0.16D, 0.05D, 0.07D);
            LepGeo.box(t, 0.2D, hookTop - 0.9D, tz, 0.05D, 0.1D, 0.07D);
        }
        t.draw();
    }
}
