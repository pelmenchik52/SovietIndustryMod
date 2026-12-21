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
 * 3D model of the KPB-10 track base crane (10 t). Class name kept so existing registrations and saves still work.
 * X is along the rails, Z is across the span, Y is up. Two box girders with walkways, trolley on top,
 * A-shaped box legs (the -Z one tapers to the foot, the +Z one is straight and carries the cab and ladder).
 */
@SideOnly(Side.CLIENT)
public class ModelGantryKKS10 {
    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double LEG_BASE = RAIL_TOP + 0.55D;
    private static final double GX = 0.72D;       // girder centre
    private static final double GW = 0.3D;        // girder half width
    private static final double WALK = 2.1D;      // outer edge of walkways
    private static final double LEG_X = 1.5D;     // leg head, hugging the girders
    private static final double LEG_W = 0.4D;     // leg head half size along the track
    private static final double LEG_D = 0.62D;    // leg head half size across the track
    private static final double FOOT_W = 0.26D;
    private static final double DECK = 1.2D;      // girder height above its bottom
    private static final double HEAD = 2.75D;     // portal crossbeam above girder bottom, clears the trolley
    private static final double NECK = 0.5D;      // the vertical leg head starts this far under the girders
    private static final double CAB_X = 1.7D;
    private static final double CAB_DROP = 2.4D;
    private static final double CAB_Z = 1.65D;    // cab centre, inboard from the +Z leg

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

    public void render(int height, int span, double trolleyZ, double hookH, float r, float g, float b) {
        render(height, span, trolleyZ, hookH, r, g, b, true);
    }

    public void render(int height, int span, double trolleyZ, double hookH, float r, float g, float b, boolean showHook) {
        Minecraft mc = Minecraft.getMinecraft();
        int key = height * 64 + span;
        Integer id = lists.get(key);
        if (id == null) {
            int base = GLAllocation.generateDisplayLists(5);
            Tessellator t = Tessellator.instance;
            for (int i = 0; i < 5; i++) {
                GL11.glNewList(base + i, GL11.GL_COMPILE);
                t.startDrawingQuads();
                if (i == 0) painted(t, height, span);
                else if (i == 1) dark(t, height, span);
                else if (i == 2) cabin(t, height, span);
                else if (i == 3) access(t, height, span);
                else glass(t, height, span);
                t.draw();
                GL11.glEndList();
            }
            id = base;
            lists.put(key, id);
        }
        Tessellator t = Tessellator.instance;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);

        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(r, g, b);
        GL11.glCallList(id);
        trolley(t, yBot, trolleyZ);

        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(DARK);
        GL11.glCallList(id + 1);
        ropes(t, yBot, trolleyZ, yBot - hookH);
        if (showHook) {
            mc.renderEngine.bindTexture(PAINT);
            GL11.glColor3f(1.0F, 0.6F, 0.1F);
            hook(t, trolleyZ, yBot - hookH);
            GL11.glColor3f(1.0F, 1.0F, 1.0F);
        }
        // light grey cab, red ladder and landing, blue glazing
        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(0.86F, 0.88F, 0.88F);
        GL11.glCallList(id + 2);
        GL11.glColor3f(0.8F, 0.16F, 0.1F);
        GL11.glCallList(id + 3);
        mc.renderEngine.bindTexture(DARK);
        GL11.glColor3f(0.6F, 0.85F, 1.0F);
        GL11.glCallList(id + 4);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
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

    /** Flat quad (used for glazing), double-sided because culling is disabled while the crane is drawn. */
    private static void quad(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4) {
        double ax = x2 - x1, ay = y2 - y1, az = z2 - z1;
        double bx = x4 - x1, by = y4 - y1, bz = z4 - z1;
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1.0E-9D) return;
        t.setNormal((float) (nx / nl), (float) (ny / nl), (float) (nz / nl));
        t.addVertexWithUV(x1, y1, z1, 0.0D, 0.0D);
        t.addVertexWithUV(x2, y2, z2, 1.0D, 0.0D);
        t.addVertexWithUV(x3, y3, z3, 1.0D, 1.0D);
        t.addVertexWithUV(x4, y4, z4, 0.0D, 1.0D);
    }

    /** Box-section member with rectangular ends (half sizes ax/az at the bottom, bx/bz at the top). */
    private static void column(Tessellator t, double x1, double y1, double z1, double ax, double az,
                               double x2, double y2, double z2, double bx, double bz) {
        int[][] c = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
        for (int i = 0; i < 4; i++) {
            int[] p = c[i], q = c[(i + 1) % 4];
            quad(t, x1 + p[0] * ax, y1, z1 + p[1] * az, x1 + q[0] * ax, y1, z1 + q[1] * az,
                x2 + q[0] * bx, y2, z2 + q[1] * bz, x2 + p[0] * bx, y2, z2 + p[1] * bz);
        }
    }

    /** Handrail with posts between two points on one level. */
    private static void rail(Tessellator t, double x1, double z1, double x2, double z2, double y) {
        double len = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        int n = Math.max(1, (int) Math.round(len / 1.4D));
        for (int i = 0; i <= n; i++) {
            double x = lerp(x1, x2, (double) i / n), z = lerp(z1, z2, (double) i / n);
            LepGeo.beam(t, x, y, z, x, y + 0.9D, z, 0.04D);
        }
        LepGeo.beam(t, x1, y + 0.9D, z1, x2, y + 0.9D, z2, 0.05D);
        LepGeo.beam(t, x1, y + 0.45D, z1, x2, y + 0.45D, z2, 0.03D);
    }

    /** Position of a leg centre along the track at the given level. */
    private static double legX(double y, double footX, double yBot) {
        return lerp(footX, LEG_X, Math.min(1.0D, (y - LEG_BASE) / (yBot - NECK - LEG_BASE)));
    }

    private static void painted(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double zFlat = zEnd - 2.5D;

        for (int s = -1; s <= 1; s += 2) {
            double x = s * GX;
            // box girder: constant depth in the middle, bottom slopes up towards the ends
            column(t, x, yBot, 0, GW, zFlat, x, yBot + DECK, 0, GW, zFlat);
            for (int e = -1; e <= 1; e += 2) {
                double a = e * zFlat, b = e * zEnd;
                for (int f = -1; f <= 1; f += 2) {
                    double fx = x + f * GW;
                    quad(t, fx, yBot, a, fx, yBot + 0.7D, b, fx, yBot + DECK, b, fx, yBot + DECK, a);
                }
                quad(t, x - GW, yBot, a, x + GW, yBot, a, x + GW, yBot + 0.7D, b, x - GW, yBot + 0.7D, b);
                quad(t, x - GW, yBot + 0.7D, b, x + GW, yBot + 0.7D, b, x + GW, yBot + DECK, b, x - GW, yBot + DECK, b);
            }
            for (double z = -zFlat; z <= zFlat; z += 1.8D) {
                LepGeo.beam(t, s * (GX + GW), yBot, z, s * (GX + GW), yBot + DECK, z, 0.06D);
            }
            LepGeo.box(t, s * (GX + WALK) * 0.5D, yBot + DECK, 0, (WALK - GX) * 0.5D, 0.04D, zEnd);
            // handrail broken where the leg heads pass through the walkway
            double gap = gauge - LEG_D - 0.1D, far = gauge + LEG_D + 0.1D;
            rail(t, s * WALK, -gap, s * WALK, gap, yBot + DECK);
            rail(t, s * WALK, far, s * WALK, zEnd, yBot + DECK);
            rail(t, s * WALK, -zEnd, s * WALK, -far, yBot + DECK);
        }
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.box(t, 0, yBot + 0.95D, e * zEnd, WALK, 0.25D, 0.14D);
            rail(t, -WALK, e * zEnd, WALK, e * zEnd, yBot + DECK);
        }

        double neck = yBot - NECK;
        for (int e = -1; e <= 1; e += 2) {
            double z = e * gauge;
            for (int s = -1; s <= 1; s += 2) {
                // tapered box leg, then the massive vertical head beside the girders with its cap
                column(t, s * footX, LEG_BASE, z, FOOT_W, 0.34D, s * LEG_X, neck, z, LEG_W, LEG_D);
                column(t, s * LEG_X, neck, z, LEG_W, LEG_D, s * LEG_X, yBot + HEAD + 0.2D, z, LEG_W, LEG_D);
                LepGeo.box(t, s * LEG_X, yBot + HEAD + 0.28D, z, LEG_W + 0.08D, 0.08D, LEG_D + 0.08D);
                LepGeo.box(t, s * LEG_X, neck, z, LEG_W + 0.06D, 0.07D, LEG_D + 0.06D);
            }
            // travel beam, saddle under the girders and crossbeam over the trolley
            LepGeo.box(t, 0, LEG_BASE + 0.05D, z, footX + 0.35D, 0.24D, 0.34D);
            LepGeo.box(t, 0, yBot - 0.25D, z, LEG_X, 0.25D, LEG_D - 0.08D);
            LepGeo.box(t, 0, yBot + HEAD - 0.02D, z, LEG_X, 0.22D, LEG_D - 0.12D);
        }
    }

    /** Caged ladder running up the +Z leg, and the short landing from it to the cab door. */
    private static void access(Tessellator t, int height, int span) {
        double z = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double neck = yBot - NECK;
        double floor = yBot - CAB_DROP;
        double low = LEG_BASE + 0.3D, top = yBot + DECK + 0.9D;
        double footLadder = footX + FOOT_W + 0.15D, headLadder = LEG_X + LEG_W + 0.15D;

        // two straight runs following the outer face of the leg
        double[][] run = { { footLadder, low, headLadder, neck }, { headLadder, neck, headLadder, top } };
        for (double[] r : run) {
            // the cage starts above head height, on the same slope as the ladder
            double cy = Math.max(r[1], low + 2.0D);
            double cx = lerp(r[0], r[2], (cy - r[1]) / (r[3] - r[1]));
            for (int s = -1; s <= 1; s += 2) {
                LepGeo.beam(t, r[0], r[1], z + s * 0.26D, r[2], r[3], z + s * 0.26D, 0.06D);
                LepGeo.beam(t, cx + 0.55D, cy, z + s * 0.38D, r[2] + 0.55D, r[3], z + s * 0.38D, 0.035D);
            }
            LepGeo.beam(t, cx + 0.55D, cy, z, r[2] + 0.55D, r[3], z, 0.035D);
        }
        for (double y = low; y < top; y += 0.3D) {
            double x = y < neck ? lerp(footLadder, headLadder, (y - low) / (neck - low)) : headLadder;
            LepGeo.beam(t, x, y, z - 0.26D, x, y, z + 0.26D, 0.04D);
        }
        for (double y = low + 2.0D; y <= top; y += 0.65D) {
            double x = y < neck ? lerp(footLadder, headLadder, (y - low) / (neck - low)) : headLadder;
            LepGeo.beam(t, x, y, z - 0.38D, x + 0.55D, y, z - 0.38D, 0.04D);
            LepGeo.beam(t, x + 0.55D, y, z - 0.38D, x + 0.55D, y, z + 0.38D, 0.04D);
            LepGeo.beam(t, x + 0.55D, y, z + 0.38D, x, y, z + 0.38D, 0.04D);
        }

        // landing
        double ladderX = lerp(footLadder, headLadder, Math.min(1.0D, (floor - low) / (neck - low)));
        double inner = CAB_X + 0.7D, outer = Math.max(inner + 0.55D, ladderX);
        double z1 = z - CAB_Z - 0.2D, z2 = z - 0.3D;
        LepGeo.box(t, (inner + outer) * 0.5D, floor - 0.04D, (z1 + z2) * 0.5D,
            (outer - inner) * 0.5D, 0.04D, (z2 - z1) * 0.5D);
        rail(t, outer, z1, outer, z2, floor);
        rail(t, inner, z1, outer, z1, floor);
    }

    private static void dark(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);

        for (int sz = -1; sz <= 1; sz += 2) {
            double z = sz * gauge;
            for (int sx = -1; sx <= 1; sx += 2) {
                double x = sx * footX;
                LepGeo.box(t, x, RAIL_TOP + 0.42D, z, 0.75D, 0.14D, 0.3D);
                for (int w = -1; w <= 1; w += 2) {
                    tube(t, x + w * 0.42D, RAIL_TOP + 0.28D, z - 0.17D, x + w * 0.42D, RAIL_TOP + 0.28D, z + 0.17D, 0.28D);
                }
            }
            // winch drum and motor on the portal crossbeam
            tube(t, -0.6D, yBot + HEAD + 0.45D, z, 0.6D, yBot + HEAD + 0.45D, z, 0.25D);
            LepGeo.box(t, 0.85D, yBot + HEAD + 0.4D, z, 0.2D, 0.2D, 0.25D);
            // trolley rails
            LepGeo.box(t, sz * GX, yBot + DECK + 0.06D, 0, 0.06D, 0.05D, zEnd - 0.2D);
        }
        // cable festoon along the +Z half of the railing
        double px = 0, py = yBot + DECK + 0.8D;
        for (double z = 0; z <= zEnd; z += 0.25D) {
            double y = yBot + DECK + 0.8D - 0.45D * Math.abs(Math.sin(z * Math.PI / 1.5D));
            if (z > 0) LepGeo.beam(t, -WALK - 0.08D, py, px, -WALK - 0.08D, y, z, 0.035D);
            px = z;
            py = y;
        }
        // pendant cable loop at the +Z end
        for (int s = 0; s <= 1; s++) {
            double z = zEnd + 0.2D + s * 0.25D;
            LepGeo.beam(t, 0.5D, yBot + 0.7D, z, 0.5D, yBot - 2.2D, z, 0.04D);
        }
        LepGeo.beam(t, 0.5D, yBot - 2.2D, zEnd + 0.2D, 0.5D, yBot - 2.2D, zEnd + 0.45D, 0.04D);
    }

    /** Operator cab hung under the girder next to the +Z leg: framed body, roof, hangers and door. */
    private static void cabin(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double f = yBot - CAB_DROP;
        double cz = gauge - CAB_Z;
        LepGeo.box(t, CAB_X, f + 0.33D, cz, 0.7D, 0.33D, 0.85D);       // lower panel
        LepGeo.box(t, CAB_X, f + 1.9D, cz, 0.7D, 0.13D, 0.85D);        // band above the windows
        LepGeo.box(t, CAB_X, f + 2.09D, cz, 0.8D, 0.06D, 0.95D);       // roof
        LepGeo.box(t, CAB_X, f + 0.02D, cz, 0.74D, 0.05D, 0.89D);      // floor frame
        LepGeo.box(t, CAB_X, f + 1.2D, cz + 0.6D, 0.69D, 0.6D, 0.24D); // solid rear wall
        for (int sx = -1; sx <= 1; sx += 2) {
            double x = CAB_X + sx * 0.66D;
            for (double dz : new double[] { -0.81D, -0.1D, 0.36D }) {
                LepGeo.beam(t, x, f + 0.6D, cz + dz, x, f + 1.8D, cz + dz, 0.09D);
            }
            LepGeo.beam(t, x, f + 1.05D, cz - 0.81D, x, f + 1.05D, cz + 0.36D, 0.05D);
        }
        LepGeo.beam(t, CAB_X, f + 0.6D, cz - 0.81D, CAB_X, f + 1.8D, cz - 0.81D, 0.07D);
        LepGeo.beam(t, CAB_X - 0.66D, f + 1.05D, cz - 0.81D, CAB_X + 0.66D, f + 1.05D, cz - 0.81D, 0.05D);
        LepGeo.box(t, CAB_X + 0.71D, f + 0.34D, cz + 0.13D, 0.02D, 0.3D, 0.24D);  // door leaf
        // hangers to the girder and the walkway
        for (int s = -1; s <= 1; s += 2) {
            double z = cz + s * 0.75D;
            LepGeo.beam(t, CAB_X - 0.55D, f + 2.1D, z, CAB_X - 0.55D, yBot + 0.1D, z, 0.16D);
            LepGeo.beam(t, CAB_X + 0.35D, f + 2.1D, z, CAB_X + 0.35D, yBot + DECK, z, 0.12D);
            LepGeo.beam(t, GX, yBot - 0.02D, z, CAB_X + 0.35D, yBot - 0.02D, z, 0.14D);
        }
        // electrical cabinet on the walkway
        LepGeo.box(t, 1.4D, yBot + DECK + 0.5D, gauge - 3.4D, 0.28D, 0.5D, 0.45D);
    }

    private static void glass(Tessellator t, int height, int span) {
        double f = height - TileEntityCraneKKS10.kksBridgeDepth(span) - CAB_DROP;
        double cz = span * 0.5D - CAB_Z;
        LepGeo.box(t, CAB_X, f + 1.22D, cz - 0.22D, 0.65D, 0.56D, 0.59D);
    }

    private static void trolley(Tessellator t, double yBot, double z) {
        t.startDrawingQuads();
        double y = yBot + DECK + 0.3D;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.box(t, s * GX, y, z, 0.14D, 0.14D, 0.9D);
            LepGeo.box(t, 0, y + 0.1D, z + s * 0.65D, GX, 0.1D, 0.12D);
        }
        tube(t, -0.45D, y + 0.35D, z, 0.45D, y + 0.35D, z, 0.28D);
        LepGeo.box(t, 0.75D, y + 0.35D, z, 0.25D, 0.22D, 0.3D);
        t.draw();
    }

    private static void ropes(Tessellator t, double yBot, double z, double hookTop) {
        t.startDrawingQuads();
        for (int p = -1; p <= 1; p += 2) {
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.beam(t, p * 0.14D, yBot + DECK + 0.6D, z + q * 0.3D, p * 0.14D, hookTop, z + q * 0.1D, 0.03D);
            }
        }
        t.draw();
    }

    /** Hook block with the two-hook spreader; the lowest point stays at the hook tip used by the load logic. */
    private static void hook(Tessellator t, double z, double top) {
        t.startDrawingQuads();
        LepGeo.box(t, 0, top - 0.2D, z, 0.2D, 0.22D, 0.22D);
        LepGeo.beam(t, 0, top - 0.4D, z, 0, top - 0.75D, z, 0.09D);
        LepGeo.box(t, 0, top - 0.72D, z, 0.1D, 0.08D, 1.3D);
        for (int s = -1; s <= 1; s += 2) {
            double hz = z + s * 1.2D;
            LepGeo.beam(t, 0, top - 0.8D, hz, 0, top - 1.02D, hz, 0.07D);
            LepGeo.beam(t, 0, top - 1.02D, hz, 0, top - 1.02D, hz - s * 0.2D, 0.07D);
            LepGeo.beam(t, 0, top - 1.02D, hz - s * 0.2D, 0, top - 0.9D, hz - s * 0.2D, 0.06D);
        }
        t.draw();
    }
}
