package com.sovietindustry.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
 * X is along the rails, Z is across the span, Y is up. Two box girders with walkways, winch trolley on top,
 * sloped A-shaped box legs sandwiched between twin vertical rounded-top U-portal brackets at 90 deg to the bridge.
 */
@SideOnly(Side.CLIENT)
public class ModelGantryKKS10 {
    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;
    private static final double LEG_BASE = RAIL_TOP + 0.55D;
    private static final double GX = 0.72D;            // girder centre
    private static final double GW = 0.30D;          // girder half width (outer girder wall at X = ±1.02D)
    private static final double WALK = 2.10D;          // outer edge of walkways

    // Twin vertical rounded-corner portal brackets ("скоби") at 90 degrees to the horizontal bridge
    private static final double PORTAL_X_IN = 1.04D;   // inner vertical face hugging the main box girder
    private static final double PORTAL_X_OUT = 1.76D;  // outer vertical face of the portal bracket
    private static final double LEG_X = 1.36D;         // sloped leg centre at the top inside the bracket slot
    private static final double CHEEK_Z = 0.54D;       // Z-offset of the two separated portal brackets
    private static final double CHEEK_D = 0.22D;       // half-thickness of each portal bracket along Z
    private static final double LEG_TOP_D = 0.30D;     // half-thickness of the sloped leg along Z (fits inside ±0.32D gap)
    private static final double FOOT_W = 0.19D;        // leg half size along X at the foot (legs widen upwards)
    private static final double LEG_TOP_W = 0.34D;     // leg half size along X at the top inside the slot
    private static final double FOOT_D = 0.21D;        // leg half size along Z at the foot
    private static final double CORNER_R_IN = 0.18D;   // inner fillet radius of the rounded portal top corners
    private static final double CORNER_R_OUT = PORTAL_X_OUT - PORTAL_X_IN - CORNER_R_IN;  // outer fillet radius of the rounded portal top corners

    private static final double DECK = 1.20D;          // girder height above its bottom
    private static final double HEAD = 3.05D;          // portal crossbeam bottom above girder bottom, clears the trolley
    private static final double LEG_OVER_DECK = 1.65D; // how far the sloped leg rises above the top of the girder
    private static final double CAB_X = TileEntityCraneKKS10.CAB_X;
    private static final double CAB_DROP = TileEntityCraneKKS10.CAB_DROP;
    private static final double CAB_Z = TileEntityCraneKKS10.CAB_Z;
    private static final double CAB_HX = 0.80D;       // cab half size across
    private static final double CAB_HZ = 0.90D;       // cab half size along the bridge

    // Walkway: runs beside the girders at their bottom level and goes round every leg
    private static final double PASS = 0.75D;          // clear width outboard of the leg
    private static final double BAY_FLAT = 0.85D;      // half length of the straight outer edge round a leg
    // Access: ladder up the front (+X) face of the +Z leg to the cab landing, then a ladder up to the walkway
    private static final double LADDER_Z_OFF = -2.05D; // upper ladder, relative to the +Z leg
    private static final double LADDER_X = GX + GW + 0.10D;  // upper ladder lies along the girder, beside the door
    private static final double HATCH_X = 1.75D;       // outer edge of the walkway hatch over that ladder
    private static final double DOOR_X = CAB_X + 0.25D; // door sits on the outer side of the back wall
    private static final double BELT = 1.45D;          // cab belt between the lower and upper windows
    private static final double SLANT = 0.40D;         // how far the lower front glass leans back at the floor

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
        if (!showHook) {
            mc.renderEngine.bindTexture(PAINT);
            GL11.glColor3f(1.0F, 0.6F, 0.1F);
            coupling(t, trolleyZ, yBot - hookH);
            GL11.glColor3f(1.0F, 1.0F, 1.0F);
        }
        if (showHook) {
            mc.renderEngine.bindTexture(PAINT);
            GL11.glColor3f(1.0F, 0.6F, 0.1F);
            hook(t, trolleyZ, yBot - hookH);
            GL11.glColor3f(1.0F, 1.0F, 1.0F);
        }
        // white cab, red ladders and landing, see-through glazing
        mc.renderEngine.bindTexture(PAINT);
        GL11.glColor3f(0.97F, 0.98F, 0.98F);
        GL11.glCallList(id + 2);
        GL11.glColor3f(0.80F, 0.16F, 0.10F);
        GL11.glCallList(id + 3);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glColor4f(0.45F, 0.65F, 0.80F, 0.24F);
        GL11.glCallList(id + 4);
        GL11.glDepthMask(true);
        if (!blend) GL11.glDisable(GL11.GL_BLEND);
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

    /** Solid capped octagonal cylinder along X (used for closed hoist winch drums). */
    private static void cappedDrumX(Tessellator t, double x1, double x2, double cy, double cz, double r) {
        tube(t, x1, cy, cz, x2, cy, cz, r);
        for (int i = 0; i < SIDES; i += 2) {
            int i1 = (i + 1) % SIDES;
            int i2 = (i + 2) % SIDES;
            quad(t, x1, cy, cz,
                x1, cy + COS[i] * r, cz + SIN[i] * r,
                x1, cy + COS[i1] * r, cz + SIN[i1] * r,
                x1, cy + COS[i2] * r, cz + SIN[i2] * r);
            quad(t, x2, cy, cz,
                x2, cy + COS[i2] * r, cz + SIN[i2] * r,
                x2, cy + COS[i1] * r, cz + SIN[i1] * r,
                x2, cy + COS[i] * r, cz + SIN[i] * r);
        }
    }

    /** Solid capped rivet / pin head protruding along Z from a flat bracket wall (no hollow open ring). */
    private static void rivetHeadZ(Tessellator t, double cx, double cy, double zBase, int dirZ, double r, double height) {
        double zCap = zBase + dirZ * height;
        // Side collar of the rivet head
        for (int i = 0; i < SIDES; i++) {
            double c0 = COS[i], s0 = SIN[i], c1 = COS[i + 1], s1 = SIN[i + 1];
            double p0y = cy + c0 * r, p0x = cx + s0 * r;
            double p1y = cy + c1 * r, p1x = cx + s1 * r;
            if (dirZ < 0) {
                quad(t, p0x, p0y, zBase, p1x, p1y, zBase, p1x, p1y, zCap, p0x, p0y, zCap);
            } else {
                quad(t, p1x, p1y, zBase, p0x, p0y, zBase, p0x, p0y, zCap, p1x, p1y, zCap);
            }
        }
        // Closed solid front cap (octagonal face)
        for (int i = 0; i < SIDES; i += 2) {
            int i1 = (i + 1) % SIDES;
            int i2 = (i + 2) % SIDES;
            double x0 = cx + SIN[i] * r, y0 = cy + COS[i] * r;
            double x1 = cx + SIN[i1] * r, y1 = cy + COS[i1] * r;
            double x2 = cx + SIN[i2] * r, y2 = cy + COS[i2] * r;
            if (dirZ < 0) {
                quad(t, cx, cy, zCap, x0, y0, zCap, x1, y1, zCap, x2, y2, zCap);
            } else {
                quad(t, cx, cy, zCap, x2, y2, zCap, x1, y1, zCap, x0, y0, zCap);
            }
        }
    }

    /** Flat quad (used for glazing, girder plates, and curved portal faces). */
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

    /** Box-section member with rectangular side walls (half sizes ax/az at bottom, bx/bz at top). */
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
            LepGeo.beam(t, x, y, z, x, y + 0.90D, z, 0.04D);
        }
        LepGeo.beam(t, x1, y + 0.90D, z1, x2, y + 0.90D, z2, 0.05D);
        LepGeo.beam(t, x1, y + 0.45D, z1, x2, y + 0.45D, z2, 0.03D);
    }

    /** Leg centre along the track: one straight slope from the foot to its top inside the portal bracket slot. */
    private static double legX(double y, double footX, double yBot) {
        double yLegTop = yBot + DECK + LEG_OVER_DECK;
        return lerp(footX, LEG_X, (y - LEG_BASE) / (yLegTop - LEG_BASE));
    }

    /** Leg half size along X at height y. */
    private static double legW(double y, double yBot) {
        return lerp(FOOT_W, LEG_TOP_W, (y - LEG_BASE) / (yBot + DECK + LEG_OVER_DECK - LEG_BASE));
    }

    /** Outer edge of the walkway where it passes a leg. */
    private static double bayOut(double footX, double yBot) {
        return legX(yBot, footX, yBot) + legW(yBot, yBot) + PASS;
    }

    /** Half length of the detour round a leg: straight outer edge plus 45 degree ends. */
    private static double bayHalf(double footX, double yBot) {
        return BAY_FLAT + bayOut(footX, yBot) - WALK;
    }

    /** Straight piece of walkway on side s with its outer handrail. */
    private static void walkway(Tessellator t, int s, double za, double zb, double y) {
        double in = GX + GW;
        LepGeo.box(t, s * (in + WALK) * 0.5D, y - 0.04D, (za + zb) * 0.5D, (WALK - in) * 0.5D, 0.04D, (zb - za) * 0.5D);
        rail(t, s * WALK, za, s * WALK, zb, y);
        int n = Math.max(1, (int) Math.round((zb - za) / 1.8D));
        for (int i = 0; i <= n; i++) {
            double z = lerp(za, zb, (double) i / n);
            LepGeo.beam(t, s * in, y - 0.13D, z, s * WALK, y - 0.13D, z, 0.08D);
        }
    }

    /** Faceted half-ring of walkway round a leg, as on the real crane. */
    private static void bay(Tessellator t, int s, double z, double footX, double yBot) {
        double out = bayOut(footX, yBot), half = bayHalf(footX, yBot), in = GX + GW;
        double[][] p = { { WALK, z - half }, { out, z - BAY_FLAT }, { out, z + BAY_FLAT }, { WALK, z + half } };
        double hi = yBot, lo = yBot - 0.08D;
        for (int i = 0; i < 3; i++) {
            double[] a = p[i], b = p[i + 1];
            // deck top, underside and edge
            face(t, s, in, hi, a[1], in, hi, b[1], b[0], hi, b[1], a[0], hi, a[1]);
            face(t, s, in, lo, a[1], a[0], lo, a[1], b[0], lo, b[1], in, lo, b[1]);
            face(t, s, a[0], lo, a[1], a[0], hi, a[1], b[0], hi, b[1], b[0], lo, b[1]);
            rail(t, s * a[0], a[1], s * b[0], b[1], yBot);
        }
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.beam(t, s * in, yBot - 0.13D, z + e * BAY_FLAT, s * out, yBot - 0.13D, z + e * BAY_FLAT, 0.09D);
        }
    }

    private static void painted(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double zEnd = gauge + TileEntityCraneKKS10.kksCantilever(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double zFlat = zEnd - 2.5D;

        for (int s = -1; s <= 1; s += 2) {
            double x = s * GX;
            // box girder side walls
            column(t, x, yBot, 0, GW, zFlat, x, yBot + DECK, 0, GW, zFlat);

            // Solid bottom flange plate (y = yBot) & top flange plate (y = yBot + DECK) tiled along the girder span
            int segs = Math.max(4, (int) Math.round((2.0D * zFlat) / 1.8D));
            for (int i = 0; i < segs; i++) {
                double za = lerp(-zFlat, zFlat, (double) i / segs);
                double zb = lerp(-zFlat, zFlat, (double) (i + 1) / segs);
                // Bottom surface facing -Y (closes the underside of the main bridge girders)
                quad(t, x - GW, yBot, za, x + GW, yBot, za, x + GW, yBot, zb, x - GW, yBot, zb);
                // Top surface facing +Y
                quad(t, x - GW, yBot + DECK, zb, x + GW, yBot + DECK, zb, x + GW, yBot + DECK, za, x - GW, yBot + DECK, za);
            }

            // Tapered cantilever ends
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

            double half = bayHalf(footX, yBot);
            walkway(t, s, -zEnd, -gauge - half, yBot);
            if (s > 0) {
                // hatch in the deck over the ladder from the cab landing
                double lz = gauge + LADDER_Z_OFF;
                walkway(t, s, -gauge + half, lz - 0.35D, yBot);
                LepGeo.box(t, (HATCH_X + WALK) * 0.5D, yBot - 0.04D, lz, (WALK - HATCH_X) * 0.5D, 0.04D, 0.35D);
                rail(t, WALK, lz - 0.35D, WALK, lz + 0.35D, yBot);
                rail(t, HATCH_X, lz - 0.35D, HATCH_X, lz + 0.35D, yBot);
                walkway(t, s, lz + 0.35D, gauge - half, yBot);
            } else {
                walkway(t, s, -gauge + half, gauge - half, yBot);
            }
            walkway(t, s, gauge + half, zEnd, yBot);
            for (int e = -1; e <= 1; e += 2) {
                bay(t, s, e * gauge, footX, yBot);
                // hanger under the tapered girder end
                LepGeo.beam(t, s * (GX + GW + 0.03D), yBot - 0.08D, e * (zEnd - 0.1D),
                    s * (GX + GW + 0.03D), yBot + 0.75D, e * (zEnd - 0.1D), 0.08D);
            }
        }
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.box(t, 0, yBot + 0.95D, e * zEnd, GX + GW, 0.25D, 0.14D);
            // the walkway is closed off at both ends
            for (int s = -1; s <= 1; s += 2) {
                rail(t, s * (GX + GW), e * zEnd, s * WALK, e * zEnd, yBot);
            }
        }

        for (int e = -1; e <= 1; e += 2) {
            double z = e * gauge;
            portal(t, z, footX, yBot);
            // travel beam at the bottom of the legs
            LepGeo.box(t, 0, LEG_BASE + 0.05D, z, footX + 0.35D, 0.24D, 0.34D);
        }
    }

    /**
     * Leg-to-portal connection:
     * - Sloped A-frame leg rises from LEG_BASE up through the girder height and ends above the girder deck
     *   (yLegTop = yBot + DECK + LEG_OVER_DECK), sandwiched cleanly in the slot between the two portal brackets.
     * - Twin U-shaped portal brackets ("скоби") stand strictly at 90 degrees (vertical legs + horizontal top beam)
     *   starting at yBot (girder bottom), straddling the sloped leg on ±CHEEK_Z with an open gap between them,
     *   and feature smooth rounded top corners.
     */
    private static void portal(Tessellator t, double z, double footX, double yBot) {
        double top = yBot + HEAD + 0.45D;
        double yLegTop = yBot + DECK + LEG_OVER_DECK;

        // 1. Sloped A-frame legs: rise at a constant angle into the vertical slot between the brackets
        for (int s = -1; s <= 1; s += 2) {
            column(t, s * footX, LEG_BASE, z, FOOT_W, FOOT_D,
                s * LEG_X, yLegTop, z, LEG_TOP_W, LEG_TOP_D);
            // Top cap plate closing the top of the sandwiched leg
            LepGeo.box(t, s * LEG_X, yLegTop + 0.02D, z, LEG_TOP_W + 0.01D, 0.025D, LEG_TOP_D + 0.01D);
            // twin lugs carrying the hinge pin that hangs the leg between the brackets
            for (int f = -1; f <= 1; f += 2) {
                LepGeo.box(t, s * LEG_X, yLegTop + 0.11D, z + f * 0.20D, 0.12D, 0.09D, 0.05D);
            }
        }

        // 2. Twin vertical U-shaped portal brackets ("скоби") at 90 degrees with rounded top corners
        for (int f = -1; f <= 1; f += 2) {
            double bz = z + f * CHEEK_Z;
            roundedPortalBracket(t, bz, CHEEK_D, PORTAL_X_IN, PORTAL_X_OUT, yBot, top, CORNER_R_IN, CORNER_R_OUT);
        }
    }

    /**
     * One vertical U-shaped bracket: a box web with rounded corners, plus raised flanges along the outer
     * and inner contours so it reads as a welded frame.
     */
    private static void roundedPortalBracket(Tessellator t, double zCenter, double halfDepth,
                                             double xIn, double xOut, double yBot, double yTop,
                                             double rIn, double rOut) {
        int segs = 6;
        double beam = rOut - rIn; // top crossbeam height
        double yBeamBot = yTop - beam;
        // matching inner / outer contour points of the right half: foot, rounded corner, middle of the beam
        double[][] in = new double[segs + 3][];
        double[][] out = new double[segs + 3][];
        in[0] = new double[] { xIn, yBot };
        out[0] = new double[] { xOut, yBot };
        for (int i = 0; i <= segs; i++) {
            double a = Math.PI * 0.5D * i / segs;
            in[i + 1] = new double[] { xIn - rIn + rIn * Math.cos(a), yBeamBot - rIn + rIn * Math.sin(a) };
            out[i + 1] = new double[] { xOut - rOut + rOut * Math.cos(a), yTop - rOut + rOut * Math.sin(a) };
        }
        in[segs + 2] = new double[] { 0.0D, yBeamBot };
        out[segs + 2] = new double[] { 0.0D, yTop };

        band(t, in, out, 0.0D, 1.0D, zCenter, halfDepth);            // web
        band(t, in, out, 0.80D, 1.02D, zCenter, halfDepth + 0.035D); // outer flange
        band(t, in, out, -0.02D, 0.18D, zCenter, halfDepth + 0.035D); // inner flange
    }

    /** Extrudes the strip lying between fractions f0..f1 of the inner-to-outer contour, mirrored to both sides. */
    private static void band(Tessellator t, double[][] in, double[][] out, double f0, double f1,
                             double zCenter, double halfDepth) {
        double z0 = zCenter - halfDepth;
        double z1 = zCenter + halfDepth;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < in.length - 1; i++) {
                double ax = lerp(in[i][0], out[i][0], f0), ay = lerp(in[i][1], out[i][1], f0);
                double bx = lerp(in[i][0], out[i][0], f1), by = lerp(in[i][1], out[i][1], f1);
                double cx = lerp(in[i + 1][0], out[i + 1][0], f1), cy = lerp(in[i + 1][1], out[i + 1][1], f1);
                double dx = lerp(in[i + 1][0], out[i + 1][0], f0), dy = lerp(in[i + 1][1], out[i + 1][1], f0);
                face(t, s, ax, ay, z1, bx, by, z1, cx, cy, z1, dx, dy, z1); // +Z
                face(t, s, dx, dy, z0, cx, cy, z0, bx, by, z0, ax, ay, z0); // -Z
                face(t, s, bx, by, z1, bx, by, z0, cx, cy, z0, cx, cy, z1); // outer edge
                face(t, s, ax, ay, z0, ax, ay, z1, dx, dy, z1, dx, dy, z0); // inner edge
                if (i == 0) face(t, s, ax, ay, z0, bx, by, z0, bx, by, z1, ax, ay, z1); // foot cap
            }
        }
    }

    /** Quad mirrored across X = 0 when s is -1, keeping the winding outward. */
    private static void face(Tessellator t, int s, double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4) {
        if (s > 0) quad(t, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
        else quad(t, -x4, y4, z4, -x3, y3, z3, -x2, y2, z2, -x1, y1, z1);
    }

    /**
     * Way up to the cab and the walkway:
     * 1) a caged ladder on the front (+X) face of the +Z leg, up to the landing;
     * 2) the landing from the leg to the cab door;
     * 3) a short straight ladder from the landing up to the walkway.
     */
    private static void access(Tessellator t, int height, int span) {
        double z = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double floor = yBot - CAB_DROP;
        double door = z - CAB_Z + CAB_HZ;

        legLadder(t, z, footX, yBot, LEG_BASE + 0.29D, floor);

        double inner = GX + GW;
        double front = legX(floor, footX, yBot) + legW(floor, yBot); // front face of the leg
        double out = Math.max(3.2D, front + 0.55D);
        double edge = z - 0.34D;                                     // landing stops beside the leg
        LepGeo.box(t, (inner + out) * 0.5D, floor - 0.04D, (door + edge) * 0.5D,
            (out - inner) * 0.5D, 0.045D, (edge - door) * 0.5D);
        rail(t, inner + 0.04D, edge, front, edge, floor);
        rail(t, out, edge, out, door, floor);
        rail(t, out, door, CAB_X + CAB_HX, door, floor);

        // brackets: posts on the girder face and a knee under the outer edge
        for (double bz : new double[] { z - 0.80D, z - 1.45D }) {
            LepGeo.beam(t, inner + 0.05D, floor - 0.80D, bz, inner + 0.05D, yBot - 0.10D, bz, 0.10D);
            LepGeo.beam(t, inner + 0.05D, floor - 0.08D, bz, out, floor - 0.08D, bz, 0.08D);
            LepGeo.beam(t, inner + 0.05D, floor - 0.80D, bz, out - 0.40D, floor - 0.08D, bz, 0.09D);
        }

        // upper ladder: flat along the girder and up through the hatch, clear of the door
        double lz = z + LADDER_Z_OFF;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, LADDER_X, floor, lz + s * 0.26D, LADDER_X, yBot + 0.90D, lz + s * 0.26D, 0.06D);
        }
        for (double y = floor + 0.30D; y <= yBot + 0.01D; y += 0.30D) {
            LepGeo.beam(t, LADDER_X, y, lz - 0.26D, LADDER_X, y, lz + 0.26D, 0.04D);
        }
    }

    /** X of the leg's front face at height y, plus a stand-off. */
    private static double frontX(double y, double footX, double yBot, double off) {
        return legX(y, footX, yBot) + legW(y, yBot) + off;
    }

    /** Ladder on the +X face of the +Z, +X leg: it leans with the leg like an ordinary ladder, never sideways. */
    private static void legLadder(Tessellator t, double z, double footX, double yBot, double y0, double floor) {
        double top = floor + 1.0D;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, frontX(y0, footX, yBot, 0.12D), y0, z + s * 0.22D,
                frontX(top, footX, yBot, 0.12D), top, z + s * 0.22D, 0.06D);
        }
        for (double y = y0 + 0.20D; y < top; y += 0.30D) {
            double x = frontX(y, footX, yBot, 0.12D);
            LepGeo.beam(t, x, y, z - 0.22D, x, y, z + 0.22D, 0.04D);
        }
        // stand-off clips into the leg face
        for (double y = y0 + 0.10D; y < top; y += 1.20D) {
            for (int s = -1; s <= 1; s += 2) {
                LepGeo.beam(t, frontX(y, footX, yBot, 0.12D), y, z + s * 0.18D,
                    frontX(y, footX, yBot, -0.02D), y, z + s * 0.18D, 0.05D);
            }
        }
        // safety cage: hoops fixed to both stiles, ending level with the landing
        double low = y0 + 2.0D;
        if (floor - low < 0.6D) return;
        for (double dz : new double[] { -0.34D, 0.0D, 0.34D }) {
            LepGeo.beam(t, frontX(low, footX, yBot, 0.80D), low, z + dz,
                frontX(floor, footX, yBot, 0.80D), floor, z + dz, 0.035D);
        }
        int n = Math.max(1, (int) Math.ceil((floor - low) / 0.75D));
        for (int i = 0; i <= n; i++) {
            double y = lerp(low, floor, (double) i / n);
            double x = frontX(y, footX, yBot, 0.12D);
            double o = frontX(y, footX, yBot, 0.80D);
            LepGeo.beam(t, x, y, z - 0.22D, x + 0.15D, y, z - 0.34D, 0.04D);
            LepGeo.beam(t, x + 0.15D, y, z - 0.34D, o, y, z - 0.34D, 0.04D);
            LepGeo.beam(t, o, y, z - 0.34D, o, y, z + 0.34D, 0.04D);
            LepGeo.beam(t, o, y, z + 0.34D, x + 0.15D, y, z + 0.34D, 0.04D);
            LepGeo.beam(t, x + 0.15D, y, z + 0.34D, x, y, z + 0.22D, 0.04D);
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

            // Solid capped rivet / hinge pin heads on the outer faces of both portal brackets (not hollow tubes)
            double yPin = yBot + DECK + LEG_OVER_DECK - 0.18D;
            double pinX = legX(yPin, footX, yBot);
            // hinge axle through the leg lugs, and the pins at the bracket corners
            double yAxle = yBot + DECK + LEG_OVER_DECK + 0.12D;
            for (int sx = -1; sx <= 1; sx += 2) {
                tube(t, sx * LEG_X, yAxle, z - CHEEK_Z, sx * LEG_X, yAxle, z + CHEEK_Z, 0.06D);
                for (int f = -1; f <= 1; f += 2) {
                    rivetHeadZ(t, sx * 1.40D, yBot + HEAD + 0.22D, z + f * (CHEEK_Z + CHEEK_D), f, 0.07D, 0.05D);
                }
            }
            double zOuterFace = CHEEK_Z + CHEEK_D;
            for (int sx = -1; sx <= 1; sx += 2) {
                // Main joint pin heads on both -Z and +Z outer walls of the portal brackets
                rivetHeadZ(t, sx * pinX, yPin, z - zOuterFace, -1, 0.075D, 0.045D);
                rivetHeadZ(t, sx * pinX, yPin, z + zOuterFace, +1, 0.075D, 0.045D);

                // Smaller structural rivet rows along the portal bracket corners
                for (int f = -1; f <= 1; f += 2) {
                    double zFace = z + f * zOuterFace;
                    for (double ry : new double[] { yBot + 0.22D, yBot + DECK - 0.20D, yBot + HEAD - 0.15D }) {
                        rivetHeadZ(t, sx * (PORTAL_X_IN + 0.18D), ry, zFace, f, 0.036D, 0.024D);
                        rivetHeadZ(t, sx * (PORTAL_X_OUT - 0.18D), ry, zFace, f, 0.036D, 0.024D);
                    }
                }
            }

            // trolley rails: rail head top is at (yBot + DECK + 0.126D)
            double rail = yBot + DECK;
            LepGeo.box(t, sz * GX, rail + 0.055D, 0, 0.15D, 0.015D, zEnd - 0.1D);   // foot
            LepGeo.box(t, sz * GX, rail + 0.080D, 0, 0.035D, 0.015D, zEnd - 0.1D);  // web
            LepGeo.box(t, sz * GX, rail + 0.108D, 0, 0.075D, 0.018D, zEnd - 0.1D);  // head
            for (int e = -1; e <= 1; e += 2) {
                LepGeo.box(t, sz * GX, rail + 0.26D, e * (zEnd - 0.22D), 0.14D, 0.14D, 0.12D);  // end stop
            }
        }
        cabControls(t, yBot - CAB_DROP, gauge - CAB_Z);
    }

    /** Operator chair, joystick knobs and door handle. */
    private static void cabControls(Tessellator t, double f, double cz) {
        double seatZ = cz + TileEntityCraneKKS10.SEAT_BACK;
        LepGeo.box(t, CAB_X, f + 0.40D, seatZ, 0.26D, 0.05D, 0.24D);             // seat
        LepGeo.box(t, CAB_X, f + 0.80D, seatZ + 0.28D, 0.26D, 0.36D, 0.05D);     // backrest
        LepGeo.box(t, CAB_X, f + 0.19D, seatZ, 0.07D, 0.17D, 0.07D);             // pedestal
        for (int s = -1; s <= 1; s += 2) {
            double x = CAB_X + s * 0.53D;
            LepGeo.beam(t, x, f + 0.68D, seatZ - 0.25D, x, f + 0.86D, seatZ - 0.28D, 0.04D);
            LepGeo.box(t, x, f + 0.88D, seatZ - 0.28D, 0.04D, 0.04D, 0.04D);
        }
        LepGeo.box(t, DOOR_X + 0.27D, f + 0.92D, cz + CAB_HZ + 0.012D, 0.025D, 0.08D, 0.012D); // door handle
        cabSeals(t, f, cz);
    }

    /** Window openings of the cab as {x, y, z} corners, shared by the frame, the seals and the glass. */
    private static List<double[][]> windows(double f, double cz) {
        List<double[][]> w = new ArrayList<double[][]>();
        double x0 = CAB_X - CAB_HX + 0.04D, x1 = CAB_X + CAB_HX - 0.04D;
        double zf = cz - CAB_HZ + 0.04D, zb = cz + CAB_HZ - 0.03D, mid = cz + 0.20D;
        // front: slanted lower window and upright upper window
        w.add(pane(x0 + 0.07D, f + 0.12D, zf + slant(0.12D), x1 - 0.07D, f + 0.12D, zf + slant(0.12D),
            x1 - 0.07D, f + BELT - 0.07D, zf + slant(BELT - 0.07D), x0 + 0.07D, f + BELT - 0.07D, zf + slant(BELT - 0.07D)));
        w.add(pane(x0 + 0.07D, f + BELT + 0.07D, zf, x1 - 0.07D, f + BELT + 0.07D, zf,
            x1 - 0.07D, f + 2.02D, zf, x0 + 0.07D, f + 2.02D, zf));
        for (double x : new double[] { x0, x1 }) {
            // sides: big slanted window in front, small one behind, a band of windows on top
            w.add(pane(x, f + 0.12D, zf + slant(0.12D) + 0.08D, x, f + 0.12D, mid - 0.08D,
                x, f + BELT - 0.07D, mid - 0.08D, x, f + BELT - 0.07D, zf + slant(BELT - 0.07D) + 0.08D));
            w.add(pane(x, f + 0.65D, mid + 0.08D, x, f + 0.65D, zb - 0.10D,
                x, f + BELT - 0.07D, zb - 0.10D, x, f + BELT - 0.07D, mid + 0.08D));
            w.add(pane(x, f + BELT + 0.07D, zf + 0.08D, x, f + BELT + 0.07D, mid - 0.06D,
                x, f + 2.02D, mid - 0.06D, x, f + 2.02D, zf + 0.08D));
            w.add(pane(x, f + BELT + 0.07D, mid + 0.06D, x, f + BELT + 0.07D, zb - 0.08D,
                x, f + 2.02D, zb - 0.08D, x, f + 2.02D, mid + 0.06D));
        }
        // window in the door
        w.add(pane(DOOR_X - 0.27D, f + 1.05D, zb, DOOR_X + 0.27D, f + 1.05D, zb,
            DOOR_X + 0.27D, f + 1.76D, zb, DOOR_X - 0.27D, f + 1.76D, zb));
        return w;
    }

    private static double[][] pane(double... v) {
        return new double[][] { { v[0], v[1], v[2] }, { v[3], v[4], v[5] }, { v[6], v[7], v[8] }, { v[9], v[10], v[11] } };
    }

    /** How far back the lower front of the cab sits at height h above the floor. */
    private static double slant(double h) {
        return h >= BELT ? 0.0D : SLANT * (BELT - h) / BELT;
    }

    private static void line(Tessellator t, double[] a, double[] b, double th) {
        LepGeo.beam(t, a[0], a[1], a[2], b[0], b[1], b[2], th);
    }

    /** Dark rubber seals round every window and round the door. */
    private static void cabSeals(Tessellator t, double f, double cz) {
        for (double[][] p : windows(f, cz)) {
            for (int i = 0; i < 4; i++) line(t, p[i], p[(i + 1) % 4], 0.035D);
        }
        double z = cz + CAB_HZ + 0.002D;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, DOOR_X + s * 0.37D, f + 0.04D, z, DOOR_X + s * 0.37D, f + 1.90D, z, 0.022D);
        }
        LepGeo.beam(t, DOOR_X - 0.37D, f + 1.90D, z, DOOR_X + 0.37D, f + 1.90D, z, 0.022D);
        LepGeo.beam(t, DOOR_X - 0.37D, f + 0.04D, z, DOOR_X + 0.37D, f + 0.04D, z, 0.022D);
    }

    /**
     * White operator cab: large glazing, lower front leaning back, upper band of windows, rounded window
     * corners, guard bars, and a flush door at the back on the side away from the upper ladder.
     */
    private static void cabin(Tessellator t, int height, int span) {
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double f = yBot - CAB_DROP;
        double cz = gauge - CAB_Z;
        double x0 = CAB_X - CAB_HX + 0.04D, x1 = CAB_X + CAB_HX - 0.04D;
        double zf = cz - CAB_HZ + 0.04D, zb = cz + CAB_HZ - 0.03D, mid = cz + 0.20D;

        LepGeo.box(t, CAB_X, f - 0.03D, (zf + SLANT + zb) * 0.5D, CAB_HX + 0.02D, 0.05D, (zb - zf - SLANT) * 0.5D + 0.03D);
        LepGeo.box(t, CAB_X, f + 2.15D, cz, CAB_HX + 0.07D, 0.06D, CAB_HZ + 0.07D);   // roof

        for (double x : new double[] { x0, x1 }) {
            // frame: slanted front post, upright upper post, middle and back posts, belt and rails
            LepGeo.beam(t, x, f, zf + SLANT, x, f + BELT, zf, 0.09D);
            LepGeo.beam(t, x, f + BELT, zf, x, f + 2.12D, zf, 0.09D);
            LepGeo.beam(t, x, f, mid, x, f + 2.10D, mid, 0.08D);
            LepGeo.beam(t, x, f, zb, x, f + 2.10D, zb, 0.09D);
            LepGeo.beam(t, x, f + BELT, zf, x, f + BELT, zb, 0.10D);
            LepGeo.beam(t, x, f + 2.06D, zf, x, f + 2.06D, zb, 0.08D);
            LepGeo.beam(t, x, f + 0.06D, zf + SLANT, x, f + 0.06D, zb, 0.09D);
            LepGeo.box(t, x, f + 0.34D, (mid + zb) * 0.5D, 0.03D, 0.30D, (zb - mid) * 0.5D); // rear side panel
        }
        LepGeo.beam(t, x0, f + 0.06D, zf + SLANT, x1, f + 0.06D, zf + SLANT, 0.09D);
        LepGeo.beam(t, x0, f + BELT, zf, x1, f + BELT, zf, 0.10D);
        LepGeo.beam(t, x0, f + 2.06D, zf, x1, f + 2.06D, zf, 0.08D);

        // guard bars across the lower front and the front side windows
        for (double h = 0.40D; h < 1.20D; h += 0.30D) {
            double z = zf + slant(h) + 0.05D;
            LepGeo.beam(t, x0, f + h, z, x1, f + h, z, 0.022D);
            LepGeo.beam(t, x0, f + h, z, x0, f + h, mid, 0.022D);
            LepGeo.beam(t, x1, f + h, z, x1, f + h, mid, 0.022D);
        }

        // rounded window corners
        for (double[][] p : windows(f, cz)) {
            for (int i = 0; i < 4; i++) {
                double[] c = p[i], a = toward(c, p[(i + 1) % 4], 0.13D), b = toward(c, p[(i + 3) % 4], 0.13D);
                double[] m = new double[3];
                for (int k = 0; k < 3; k++) m[k] = c[k] + 0.28D * (a[k] - c[k] + b[k] - c[k]);
                both(t, c, a, m, b);
            }
        }

        // back wall: fixed panels and a flush door on the outer side
        double left = DOOR_X - 0.38D, right = DOOR_X + 0.38D, inner = CAB_X - CAB_HX;
        double outer = CAB_X + CAB_HX;
        LepGeo.box(t, (inner + left) * 0.5D, f + 0.72D, zb, (left - inner) * 0.5D, 0.72D, 0.03D);
        LepGeo.box(t, (right + outer) * 0.5D, f + 1.05D, zb, (outer - right) * 0.5D, 1.05D, 0.03D);
        LepGeo.box(t, (inner + right) * 0.5D, f + 2.01D, zb, (right - inner) * 0.5D, 0.11D, 0.03D);
        LepGeo.box(t, DOOR_X, f + 0.53D, zb, 0.38D, 0.52D, 0.03D);
        LepGeo.box(t, DOOR_X, f + 1.83D, zb, 0.38D, 0.07D, 0.03D);
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.box(t, DOOR_X + s * 0.325D, f + 1.405D, zb, 0.055D, 0.355D, 0.03D);
            // control consoles on both sides of the chair
            double seatZ = cz + TileEntityCraneKKS10.SEAT_BACK;
            LepGeo.box(t, CAB_X + s * 0.56D, f + 0.34D, seatZ - 0.20D, 0.14D, 0.34D, 0.30D);
        }

        // mounting: hangers on the girder face, floor beams and roof ties
        for (int s = -1; s <= 1; s += 2) {
            double z = cz + s * 0.45D;
            LepGeo.box(t, GX + GW, (f + yBot) * 0.5D - 0.07D, z, 0.06D, (yBot - f) * 0.5D + 0.05D, 0.08D);
            LepGeo.box(t, (GX + GW + x1) * 0.5D, f - 0.13D, z, (x1 - GX - GW) * 0.5D, 0.05D, 0.08D);
            LepGeo.box(t, (GX + GW + x0) * 0.5D, f + 2.12D, z, (x0 - GX - GW) * 0.5D + 0.04D, 0.05D, 0.08D);
        }
        // narrow electrical cabinet on the walkway
        LepGeo.box(t, 1.22D, yBot + 0.5D, gauge - 5.4D, 0.18D, 0.5D, 0.35D);
    }

    private static double[] toward(double[] a, double[] b, double d) {
        double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2];
        double k = d / Math.sqrt(x * x + y * y + z * z);
        return new double[] { a[0] + x * k, a[1] + y * k, a[2] + z * k };
    }

    /** Thin sheet seen from both sides. */
    private static void both(Tessellator t, double[] a, double[] b, double[] c, double[] d) {
        quad(t, a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], d[0], d[1], d[2]);
        quad(t, d[0], d[1], d[2], c[0], c[1], c[2], b[0], b[1], b[2], a[0], a[1], a[2]);
    }

    /** Thin panes, drawn translucent so the operator can look through them. */
    private static void glass(Tessellator t, int height, int span) {
        double f = height - TileEntityCraneKKS10.kksBridgeDepth(span) - CAB_DROP;
        for (double[][] p : windows(f, span * 0.5D - CAB_Z)) both(t, p[0], p[1], p[2], p[3]);
    }

    /**
     * Hoist trolley: wheeled frame with end decks and handrails, twin winch drums, a large round reducer on the
     * +X side, motor and control cabinet. Everything stays within |X| < PORTAL_X_IN so it passes the brackets.
     * The black drums and bolts are drawn in ropes(), with the dark texture.
     */
    private static void trolley(Tessellator t, double yBot, double z) {
        t.startDrawingQuads();
        double railTop = yBot + DECK + 0.126D;
        double sideY = railTop + 0.21D;
        double drumY = sideY + 0.40D;
        double deck = sideY + 0.16D;

        for (int s = -1; s <= 1; s += 2) {
            LepGeo.box(t, s * GX, sideY, z, 0.16D, 0.13D, 0.95D);              // side beams over the wheels
            LepGeo.box(t, 0.0D, sideY + 0.03D, z + s * 0.68D, GX, 0.10D, 0.10D); // crossbeams
            LepGeo.box(t, 0.0D, deck, z + s * 0.80D, GX + 0.22D, 0.03D, 0.17D);  // end decks
            // end handrails
            double ez = z + s * 0.95D;
            double h = s > 0 ? 0.80D : 0.62D;
            for (double x : new double[] { -0.92D, 0.0D, 0.92D }) {
                LepGeo.beam(t, x, deck, ez, x, deck + h, ez, 0.04D);
            }
            LepGeo.beam(t, -0.92D, deck + h, ez, 0.92D, deck + h, ez, 0.05D);
            LepGeo.beam(t, -0.92D, deck + h * 0.5D, ez, 0.92D, deck + h * 0.5D, ez, 0.03D);
        }
        // drum bearing walls
        LepGeo.box(t, -0.70D, sideY + 0.24D, z, 0.05D, 0.24D, 0.52D);
        LepGeo.box(t, 0.50D, sideY + 0.24D, z, 0.05D, 0.24D, 0.52D);
        // large round reducer with its hub, and the box behind it
        cappedDrumX(t, 0.55D, 0.80D, drumY, z + 0.18D, 0.40D);
        cappedDrumX(t, 0.80D, 0.88D, drumY, z + 0.18D, 0.13D);
        LepGeo.box(t, 0.68D, drumY - 0.04D, z - 0.34D, 0.13D, 0.24D, 0.22D);
        // electric motor in front of the drums and control cabinet at the other side
        cappedDrumX(t, -0.20D, 0.40D, sideY + 0.24D, z - 0.62D, 0.14D);
        LepGeo.box(t, -0.90D, deck + 0.30D, z - 0.50D, 0.12D, 0.30D, 0.22D);
        t.draw();
    }

    private static void ropes(Tessellator t, double yBot, double z, double hookTop) {
        t.startDrawingQuads();
        double railTop = yBot + DECK + 0.126D;
        double wheelR = 0.17D;
        double wy = railTop + wheelR;
        double drumY = railTop + 0.61D;

        // Trolley wheels riding directly on the rail heads with inner/outer guide flanges
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
                double wz = z + f * 0.68D;
                tube(t, s * GX - 0.09D, wy, wz, s * GX + 0.09D, wy, wz, wheelR);
                tube(t, s * GX - 0.11D, wy, wz, s * GX - 0.09D, wy, wz, wheelR + 0.03D);
                tube(t, s * GX + 0.09D, wy, wz, s * GX + 0.11D, wy, wz, wheelR + 0.03D);
            }
        }
        // twin winch drums with rope-winding ridges
        for (int q = -1; q <= 1; q += 2) {
            double dz = z + q * 0.25D;
            cappedDrumX(t, -0.65D, 0.45D, drumY, dz, 0.22D);
            for (double x = -0.55D; x < 0.40D; x += 0.18D) {
                tube(t, x, drumY, dz, x + 0.08D, drumY, dz, 0.245D);
            }
        }
        // bolts on the reducer cover
        for (int i = 0; i < SIDES; i += 2) {
            double y = drumY + COS[i] * 0.27D, bz = z + 0.18D + SIN[i] * 0.27D;
            cappedDrumX(t, 0.80D, 0.83D, y, bz, 0.05D);
        }
        // Hoist ropes from the drums down through the open trolley frame
        for (int p = -1; p <= 1; p += 2) {
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.beam(t, p * 0.14D, drumY - 0.20D, z + q * 0.25D, p * 0.14D, hookTop, z + q * 0.10D, 0.03D);
            }
        }
        t.draw();
    }

    /**
     * Shackle block for a bucket or claw: the four ropes end inside it and it grips the eye on top
     * of the attachment, which sits at the same height as the rope ends.
     */
    private static void coupling(Tessellator t, double z, double top) {
        t.startDrawingQuads();
        LepGeo.box(t, 0, top - 0.02D, z, 0.2D, 0.15D, 0.17D);
        LepGeo.beam(t, -0.25D, top - 0.08D, z, 0.25D, top - 0.08D, z, 0.07D);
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