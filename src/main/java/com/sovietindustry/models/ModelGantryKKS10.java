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
    private static final double LEG_X = 1.4D;     // leg centre where it closes into the portal crossbeam
    private static final double LEG_W = 0.4D;     // leg head half size along the track
    private static final double LEG_D = 0.75D;    // leg head half size across the track
    private static final double FOOT_W = 0.26D;   // leg half size along the track at the foot
    private static final double DECK = 1.2D;      // girder height above its bottom
    private static final double HEAD = 2.75D;     // portal crossbeam above girder bottom, clears the trolley
    private static final double CAB_X = 1.85D;
    private static final double CAB_DROP = 1.1D;     // cab floor below the girders, its roof meets the platform
    private static final double TOP_LADDER_X = 1.25D; // ladder from the girder walkway up to the crossbeam deck
    private static final double CAB_Z = 2.75D;    // cab centre, inboard from the +Z leg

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

    /** Leg centre along the track: one straight slope from the foot to the portal crossbeam. */
    private static double legX(double y, double footX, double yBot) {
        return lerp(footX, LEG_X, (y - LEG_BASE) / (yBot + HEAD + 0.45D - LEG_BASE));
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
            // handrails only along the outer edge; on the cab side open where the platform over the cab joins
            if (s > 0) {
                rail(t, WALK, -zEnd, WALK, gauge - CAB_Z - 1.0D, yBot + DECK);
                rail(t, WALK, gauge - 0.85D, WALK, zEnd, yBot + DECK);
            } else {
                rail(t, -WALK, -zEnd, -WALK, zEnd, yBot + DECK);
            }
        }
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.box(t, 0, yBot + 0.95D, e * zEnd, WALK, 0.25D, 0.14D);
            // end handrails stop short of the trolley track
            for (int s = -1; s <= 1; s += 2) {
                rail(t, s * (GX + 0.3D), e * zEnd, s * WALK, e * zEnd, yBot + DECK);
            }
        }

        for (int e = -1; e <= 1; e += 2) {
            double z = e * gauge;
            portal(t, z, footX, yBot);
            // travel beam and the saddle carrying the girders between the legs
            LepGeo.box(t, 0, LEG_BASE + 0.05D, z, footX + 0.35D, 0.24D, 0.34D);
            LepGeo.box(t, 0, yBot - 0.28D, z, legX(yBot - 0.28D, footX, yBot), 0.28D, 0.55D);
        }
    }

    /**
     * A-frame of one end: two straight box legs pass outside the girders at one slope and are closed by the
     * portal crossbeam. Nothing stands inside the opening, so the trolley runs through.
     */
    private static void portal(Tessellator t, double z, double footX, double yBot) {
        double top = yBot + HEAD + 0.45D;
        for (int s = -1; s <= 1; s += 2) {
            column(t, s * footX, LEG_BASE, z, FOOT_W, 0.34D, s * LEG_X, top, z, 0.32D, 0.7D);
            LepGeo.box(t, s * LEG_X, top + 0.06D, z, 0.4D, 0.08D, 0.78D);
            // plate tying the leg to the girder side
            double in = legX(yBot + 0.3D, footX, yBot);
            LepGeo.box(t, s * (GX + GW + in) * 0.5D, yBot + 0.3D, z, (in - GX - GW) * 0.5D, 0.3D, 0.45D);
        }
        LepGeo.box(t, 0, yBot + HEAD + 0.1D, z, LEG_X + 0.1D, 0.3D, 0.62D);
        double under = yBot + HEAD - 0.2D, in = legX(under, footX, yBot) - 0.3D;
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
                double pz = z + f * 0.55D;
                quad(t, s * in, under, pz, s * (in - 0.3D), under, pz, s * in, under - 0.4D, pz, s * in, under - 0.4D, pz);
            }
        }
        // service deck on top of the crossbeam with a railing; the +X side of the -Z rail is left open at the ladder hatch
        double deck = top + 0.14D, rx = LEG_X + 0.35D;
        LepGeo.box(t, 0, deck - 0.04D, z, rx, 0.04D, 0.75D);
        for (int f = -1; f <= 1; f += 2) {
            if (f < 0 && z > 0) {
                rail(t, -rx, z + f * 0.75D, TOP_LADDER_X - 0.45D, z + f * 0.75D, deck);
                rail(t, TOP_LADDER_X + 0.45D, z + f * 0.75D, rx, z + f * 0.75D, deck);
            } else {
                rail(t, -rx, z + f * 0.75D, rx, z + f * 0.75D, deck);
            }
            rail(t, f * rx, z - 0.75D, f * rx, z + 0.75D, deck);
        }
    }

    /**
     * Way into the cab: ladder up the +Z leg to the fenced landing at the cab door, second ladder from the landing
     * to the platform over the cab, which opens onto the girder walkway.
     */
    private static void access(Tessellator t, int height, int span) {
        double z = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double floor = yBot - CAB_DROP;
        double deck = yBot + DECK;
        double cz = z - CAB_Z;
        double low = LEG_BASE + 0.3D;
        double offset = 0.45D;

        ladder(t, legX(low, footX, yBot) + offset, low, legX(floor + 1.0D, footX, yBot) + offset, floor + 1.0D,
            z, low + 2.0D, floor - 0.1D);

        // fenced landing at the cab door with a step out to the leg ladder
        double inner = GX + GW, outer = 3.3D;
        double z1 = cz + 0.85D, z2 = z - 0.75D, z3 = z + 0.3D;
        double step = legX(floor, footX, yBot) + offset + 0.02D;
        LepGeo.box(t, (inner + outer) * 0.5D, floor - 0.04D, (z1 + z2) * 0.5D,
            (outer - inner) * 0.5D, 0.05D, (z2 - z1) * 0.5D);
        LepGeo.box(t, (step + outer) * 0.5D, floor - 0.04D, (z2 + z3) * 0.5D,
            (outer - step) * 0.5D, 0.05D, (z3 - z2) * 0.5D);
        rail(t, CAB_X + 0.85D, z1, outer, z1, floor);
        rail(t, outer, z1, outer, z3, floor);
        rail(t, step, z3, outer, z3, floor);

        double ladderX = outer - 0.15D, ladderZ = z - 1.25D;
        ladder(t, ladderX, floor, ladderX, deck + 1.0D, ladderZ, floor + 2.0D, deck + 0.9D);

        // platform over the cab, joined to the walkway and the head balcony
        double edge = ladderX - 0.1D, p1 = cz - 1.0D, p2 = z - 0.85D;
        LepGeo.box(t, (WALK + edge) * 0.5D, deck, (p1 + p2) * 0.5D, (edge - WALK) * 0.5D, 0.04D, (p2 - p1) * 0.5D);
        rail(t, WALK, p1, edge, p1, deck);
        rail(t, WALK, p2, edge, p2, deck);
        rail(t, edge, p1, edge, ladderZ - 0.35D, deck);

        // caged ladder from the girder walkway, beside the +Z leg, up to the service deck on the portal crossbeam
        double topDeck = yBot + HEAD + 0.45D + 0.14D;
        double lz = z - 0.74D;
        ladderZ(t, TOP_LADDER_X, deck, topDeck + 0.95D, lz, yBot + 2.2D, topDeck - 0.1D);
    }

    /** Vertical ladder against a face that looks to -Z, with a cage on the -Z side between the two heights. */
    private static void ladderZ(Tessellator t, double x, double y1, double y2, double z, double cageLow, double cageTop) {
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, x + s * 0.26D, y1, z, x + s * 0.26D, y2, z, 0.06D);
        }
        for (double y = y1 + 0.2D; y < y2; y += 0.3D) {
            LepGeo.beam(t, x - 0.26D, y, z, x + 0.26D, y, z, 0.04D);
        }
        for (int s = -1; s <= 1; s++) {
            LepGeo.beam(t, x + s * 0.38D, cageLow, z - 0.55D, x + s * 0.38D, cageTop, z - 0.55D, 0.035D);
        }
        int n = Math.max(1, (int) Math.round((cageTop - cageLow) / 0.65D));
        for (int i = 0; i <= n; i++) {
            double y = lerp(cageLow, cageTop, (double) i / n);
            LepGeo.beam(t, x - 0.38D, y, z, x - 0.38D, y, z - 0.55D, 0.04D);
            LepGeo.beam(t, x - 0.38D, y, z - 0.55D, x + 0.38D, y, z - 0.55D, 0.04D);
            LepGeo.beam(t, x + 0.38D, y, z - 0.55D, x + 0.38D, y, z, 0.04D);
        }
    }

    /** Straight ladder from (x1, y1) to (x2, y2), with a cage on the +X side between the two levels. */
    private static void ladder(Tessellator t, double x1, double y1, double x2, double y2, double z,
                               double cageLow, double cageTop) {
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, x1, y1, z + s * 0.26D, x2, y2, z + s * 0.26D, 0.06D);
        }
        for (double y = y1 + 0.2D; y < y2; y += 0.3D) {
            double x = lerp(x1, x2, (y - y1) / (y2 - y1));
            LepGeo.beam(t, x, y, z - 0.26D, x, y, z + 0.26D, 0.04D);
        }
        if (cageTop <= cageLow) return;
        double xa = lerp(x1, x2, (cageLow - y1) / (y2 - y1)), xb = lerp(x1, x2, (cageTop - y1) / (y2 - y1));
        for (int s = -1; s <= 1; s++) {
            LepGeo.beam(t, xa + 0.55D, cageLow, z + s * 0.38D, xb + 0.55D, cageTop, z + s * 0.38D, 0.035D);
        }
        int n = Math.max(1, (int) Math.round((cageTop - cageLow) / 0.65D));
        for (int i = 0; i <= n; i++) {
            double y = lerp(cageLow, cageTop, (double) i / n);
            double x = lerp(x1, x2, (y - y1) / (y2 - y1));
            LepGeo.beam(t, x, y, z - 0.38D, x + 0.55D, y, z - 0.38D, 0.04D);
            LepGeo.beam(t, x + 0.55D, y, z - 0.38D, x + 0.55D, y, z + 0.38D, 0.04D);
            LepGeo.beam(t, x + 0.55D, y, z + 0.38D, x, y, z + 0.38D, 0.04D);
        }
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
            // trolley rails
            double rail = yBot + DECK;
            LepGeo.box(t, sz * GX, rail + 0.055D, 0, 0.15D, 0.015D, zEnd - 0.1D);   // foot
            LepGeo.box(t, sz * GX, rail + 0.08D, 0, 0.035D, 0.015D, zEnd - 0.1D);   // web
            LepGeo.box(t, sz * GX, rail + 0.108D, 0, 0.075D, 0.018D, zEnd - 0.1D);  // head
            for (int e = -1; e <= 1; e += 2) {
                LepGeo.box(t, sz * GX, rail + 0.26D, e * (zEnd - 0.22D), 0.14D, 0.14D, 0.12D);  // end stop
            }
        }
        // cab door: frame, window and handle
        double f = yBot - CAB_DROP, dx = CAB_X + 0.18D, dz = gauge - CAB_Z + 0.88D;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, dx + s * 0.38D, f + 0.05D, dz, dx + s * 0.38D, f + 1.83D, dz, 0.05D);
        }
        LepGeo.beam(t, dx - 0.38D, f + 1.83D, dz, dx + 0.38D, f + 1.83D, dz, 0.05D);
        // dark doorway standing proud of the cab wall so the opening reads from outside
        LepGeo.box(t, dx, f + 0.94D, dz + 0.02D, 0.35D, 0.89D, 0.03D);
        LepGeo.box(t, dx, f + 0.03D, dz + 0.1D, 0.4D, 0.03D, 0.12D);   // threshold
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

    /** Operator cab fixed to the side of the girder under the platform; panoramic front on +X, door towards the leg. */
    private static void cabin(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double f = yBot - CAB_DROP;
        double cz = gauge - CAB_Z;
        LepGeo.box(t, CAB_X, f + 0.23D, cz, 0.8D, 0.23D, 0.85D);        // lower panel
        LepGeo.box(t, CAB_X, f + 2.02D, cz, 0.8D, 0.15D, 0.85D);        // band above the windows
        LepGeo.box(t, CAB_X, f + 2.2D, cz, 0.87D, 0.05D, 0.92D);        // roof, right under the platform
        LepGeo.box(t, CAB_X, f, cz, 0.84D, 0.07D, 0.89D);               // floor frame
        LepGeo.box(t, CAB_X - 0.55D, f + 1.15D, cz, 0.26D, 0.75D, 0.84D); // back wall at the girder
        // front: two tall panes between three mullions
        for (double dz : new double[] { -0.81D, 0.0D, 0.81D }) {
            LepGeo.beam(t, CAB_X + 0.77D, f + 0.4D, cz + dz, CAB_X + 0.77D, f + 1.9D, cz + dz, 0.11D);
        }
        LepGeo.beam(t, CAB_X + 0.77D, f + 1.55D, cz - 0.81D, CAB_X + 0.77D, f + 1.55D, cz + 0.81D, 0.05D);
        // side windows frames
        for (int sz = -1; sz <= 1; sz += 2) {
            for (double dx : new double[] { -0.3D, 0.76D }) {
                LepGeo.beam(t, CAB_X + dx, f + 0.4D, cz + sz * 0.81D, CAB_X + dx, f + 1.9D, cz + sz * 0.81D, 0.11D);
            }
        }
        // door leaf standing open, hinged at the leg-side edge and swung out over the landing
        double hx = CAB_X + 0.18D - 0.38D, hz = cz + 0.9D;
        double ox = hx + 0.76D * Math.cos(Math.toRadians(75.0D)), oz = hz + 0.76D * Math.sin(Math.toRadians(75.0D));
        quad(t, hx, f + 0.05D, hz, ox, f + 0.05D, oz, ox, f + 1.83D, oz, hx, f + 1.83D, hz);
        // rigid mounting: box columns on the girder face and beams under the platform
        for (int s = -1; s <= 1; s += 2) {
            double z = cz + s * 0.65D;
            LepGeo.box(t, GX + GW + 0.08D, (f + yBot + DECK) * 0.5D, z, 0.1D, (yBot + DECK - f) * 0.5D, 0.14D);
            LepGeo.box(t, CAB_X - 0.1D, f - 0.14D, z, 0.85D, 0.1D, 0.1D);
            LepGeo.box(t, (GX + CAB_X + 0.8D) * 0.5D, yBot + DECK - 0.1D, z, (CAB_X + 0.8D - GX) * 0.5D, 0.08D, 0.12D);
        }
        // electrical cabinet on the walkway
        LepGeo.box(t, 1.4D, yBot + DECK + 0.5D, gauge - 5.0D, 0.28D, 0.5D, 0.45D);
    }

    private static void glass(Tessellator t, int height, int span) {
        double f = height - TileEntityCraneKKS10.kksBridgeDepth(span) - CAB_DROP;
        double cz = span * 0.5D - CAB_Z;
        LepGeo.box(t, CAB_X, f + 1.16D, cz, 0.76D, 0.72D, 0.81D);
    }

    private static void trolley(Tessellator t, double yBot, double z) {
        t.startDrawingQuads();
        double y = yBot + DECK + 0.45D;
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
        // trolley wheels on the rails
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
                double wy = yBot + DECK + 0.266D, wz = z + f * 0.65D;
                tube(t, s * GX - 0.07D, wy, wz, s * GX + 0.07D, wy, wz, 0.14D);
            }
        }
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
        LepGeo.box(t, 0, top - 0.72D, z, 0.1D, 0.08D, TileEntityCraneKKS10.HOOK_SPREAD + 0.15D);
        for (int s = -1; s <= 1; s += 2) {
            double hz = z + s * TileEntityCraneKKS10.HOOK_SPREAD;
            LepGeo.beam(t, 0, top - 0.8D, hz, 0, top - 1.02D, hz, 0.07D);
            LepGeo.beam(t, 0, top - 1.02D, hz, 0, top - 1.02D, hz - s * 0.2D, 0.07D);
            LepGeo.beam(t, 0, top - 1.02D, hz - s * 0.2D, 0, top - 0.9D, hz - s * 0.2D, 0.06D);
        }
        t.draw();
    }
}
