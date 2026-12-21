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
    private static final double FOOT_W = 0.26D;        // leg half size along X at the foot
    private static final double LEG_TOP_W = 0.24D;     // leg half size along X at the top inside the slot
    private static final double CORNER_R_IN = 0.18D;   // inner fillet radius of the rounded portal top corners
    private static final double CORNER_R_OUT = PORTAL_X_OUT - PORTAL_X_IN - CORNER_R_IN;  // outer fillet radius of the rounded portal top corners

    private static final double DECK = 1.20D;          // girder height above its bottom
    private static final double HEAD = 3.05D;          // portal crossbeam bottom above girder bottom, clears the trolley
    private static final double LEG_OVER_DECK = 1.65D; // how far the sloped leg rises above the top of the girder
    private static final double CAB_X = 1.85D;
    private static final double CAB_DROP = 1.10D;      // cab floor below the girders, its roof meets the platform
    private static final double CAB_Z = 2.75D;         // cab centre, inboard from the +Z leg

    // Cab access platform and upper hatch coordinates
    private static final double PLAT_OUTER_X = 3.45D;
    private static final double UP_LADDER_X = 2.75D;
    private static final double UP_LADDER_Z_OFF = -1.25D; // relative to +Z leg centre (gauge)
    private static final double HATCH_HALF_Z = 0.42D;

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
        GL11.glColor3f(0.80F, 0.16F, 0.10F);
        GL11.glCallList(id + 3);
        mc.renderEngine.bindTexture(DARK);
        GL11.glColor3f(0.60F, 0.85F, 1.0F);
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
            LepGeo.box(t, s * (GX + WALK) * 0.5D, yBot + DECK, 0, (WALK - GX) * 0.5D, 0.04D, zEnd);

            // handrails only along the outer edge; on the cab side open seamlessly where the upper red platform joins
            if (s > 0) {
                double p1 = gauge - CAB_Z - 1.0D;
                double p2 = gauge + UP_LADDER_Z_OFF + HATCH_HALF_Z;
                rail(t, WALK, -zEnd, WALK, p1, yBot + DECK);
                rail(t, WALK, p2, WALK, zEnd, yBot + DECK);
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
            column(t, s * footX, LEG_BASE, z, FOOT_W, 0.30D,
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

        // 3. Service balcony around the leg at girder bottom level (not on the +Z/+X corner: the cab ladder is there)
        double outer = Math.max(PORTAL_X_OUT + 0.50D, legX(yBot, footX, yBot) + 0.50D);
        double hz = CHEEK_Z + CHEEK_D + 0.10D;
        for (int s = -1; s <= 1; s += 2) {
            if (s > 0 && z > 0) continue;
            LepGeo.box(t, s * (PORTAL_X_IN + outer) * 0.5D, yBot - 0.04D, z, (outer - PORTAL_X_IN) * 0.5D, 0.04D, hz);
            rail(t, s * outer, z - hz, s * outer, z + hz, yBot);
            rail(t, s * (PORTAL_X_IN + 0.04D), z - hz, s * outer, z - hz, yBot);
            rail(t, s * (PORTAL_X_IN + 0.04D), z + hz, s * outer, z + hz, yBot);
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
     * Way into the cab and up to the girder walkway:
     * 1) Sloped caged ladder up the +Z leg to the lower red landing (clear exit in -Z, cage ends flush at +0.90D).
     * 2) Flush lower landing aligned with the cabin threshold (cz + 0.89D), upper ladder shifted to X = 2.75D
     *    so the cabin doorway and swinging door are completely unobstructed.
     * 3) Upper red platform with a rectangular ladder hatch cutout and open -X edge directly into the main walkway.
     */
    private static void access(Tessellator t, int height, int span) {
        double z = span * 0.5D;
        double yBot = height - TileEntityCraneKKS10.kksBridgeDepth(span);
        double footX = TileEntityCraneKKS10.kksFootX(height);
        double floor = yBot - CAB_DROP;
        double deck = yBot + DECK;
        double cz = z - CAB_Z;
        double low = LEG_BASE + 0.30D;
        double offset = 0.45D;

        ladder(t, legX(low, footX, yBot) + offset, low,
            legX(floor + 0.90D, footX, yBot) + offset, floor + 0.90D,
            z, low + 2.0D, floor, floor + 0.90D, true);

        // Lower red landing platform flush with the cabin threshold (z1 = cz + 0.89D)
        double inner = GX + GW;
        double outer = PLAT_OUTER_X;
        double z1 = cz + 0.89D;
        double z2 = z - 0.55D;
        double z3 = z + 0.44D;
        double step = legX(floor, footX, yBot) + offset - 0.04D;

        LepGeo.box(t, (inner + outer) * 0.5D, floor - 0.04D, (z1 + z2) * 0.5D,
            (outer - inner) * 0.5D, 0.045D, (z2 - z1) * 0.5D);
        LepGeo.box(t, (step + outer) * 0.5D, floor - 0.04D, (z2 + z3) * 0.5D,
            (outer - step) * 0.5D, 0.045D, (z3 - z2) * 0.5D);

        rail(t, CAB_X + 0.84D, z1, outer, z1, floor);
        rail(t, outer, z1, outer, z3, floor);
        rail(t, step, z3, outer, z3, floor);
        rail(t, step, z2, step, z3, floor);

        // Upper-leading vertical ladder shifted outward (UP_LADDER_X = 2.75D) clear of the cabin door
        double ladderZ = z + UP_LADDER_Z_OFF;
        ladder(t, UP_LADDER_X, floor, UP_LADDER_X, deck + 0.90D,
            ladderZ, floor + 2.0D, deck, deck + 0.90D, true);

        // Upper red platform at girder walkway height (deck) with rectangular hatch opening & open walkway edge
        double p1 = cz - 1.0D;
        double hatchZ0 = ladderZ - HATCH_HALF_Z;
        double hatchZ1 = ladderZ + HATCH_HALF_Z;
        double p2 = hatchZ1;
        double hatchX0 = UP_LADDER_X - 0.05D;

        LepGeo.box(t, (WALK + outer) * 0.5D, deck, (p1 + hatchZ0) * 0.5D,
            (outer - WALK) * 0.5D, 0.04D, (hatchZ0 - p1) * 0.5D);
        LepGeo.box(t, (WALK + hatchX0) * 0.5D, deck, (hatchZ0 + p2) * 0.5D,
            (hatchX0 - WALK) * 0.5D, 0.04D, (p2 - hatchZ0) * 0.5D);

        rail(t, WALK, p1, outer, p1, deck);
        rail(t, WALK, p2, outer, p2, deck);
        rail(t, outer, p1, outer, hatchZ0, deck);
    }

    /**
     * Straight ladder from (x1, y1) to (x2, y2), with a safety cage on the +X side.
     * Above exitFloor, if openExitMinusZ is true, the -Z cage bars are omitted so the player can step off cleanly.
     */
    private static void ladder(Tessellator t, double x1, double y1, double x2, double y2, double z,
                               double cageLow, double exitFloor, double cageTop, boolean openExitMinusZ) {
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, x1, y1, z + s * 0.26D, x2, y2, z + s * 0.26D, 0.06D);
        }
        for (double y = y1 + 0.2D; y < y2 - 0.05D; y += 0.3D) {
            double x = lerp(x1, x2, (y - y1) / (y2 - y1));
            LepGeo.beam(t, x, y, z - 0.26D, x, y, z + 0.26D, 0.04D);
        }
        if (cageTop <= cageLow) return;

        double xa = lerp(x1, x2, (cageLow - y1) / (y2 - y1));
        double xb = lerp(x1, x2, (cageTop - y1) / (y2 - y1));
        double xExit = lerp(x1, x2, Math.max(0.0D, Math.min(1.0D, (exitFloor - y1) / (y2 - y1))));

        LepGeo.beam(t, xa + 0.55D, cageLow, z, xb + 0.55D, cageTop, z, 0.035D);
        LepGeo.beam(t, xa + 0.55D, cageLow, z + 0.38D, xb + 0.55D, cageTop, z + 0.38D, 0.035D);
        if (openExitMinusZ && exitFloor > cageLow) {
            LepGeo.beam(t, xa + 0.55D, cageLow, z - 0.38D, xExit + 0.55D, exitFloor, z - 0.38D, 0.035D);
        } else if (!openExitMinusZ) {
            LepGeo.beam(t, xa + 0.55D, cageLow, z - 0.38D, xb + 0.55D, cageTop, z - 0.38D, 0.035D);
        }

        int n = Math.max(1, (int) Math.round((cageTop - cageLow) / 0.65D));
        for (int i = 0; i <= n; i++) {
            double y = lerp(cageLow, cageTop, (double) i / n);
            double x = lerp(x1, x2, (y - y1) / (y2 - y1));
            boolean isExitZone = openExitMinusZ && y > exitFloor + 0.05D;
            if (!isExitZone) {
                LepGeo.beam(t, x, y, z - 0.38D, x + 0.55D, y, z - 0.38D, 0.04D);
            }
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
        // cab door: frame, doorway and threshold
        double f = yBot - CAB_DROP, dx = CAB_X + 0.18D, dz = gauge - CAB_Z + 0.88D;
        for (int s = -1; s <= 1; s += 2) {
            LepGeo.beam(t, dx + s * 0.38D, f + 0.05D, dz, dx + s * 0.38D, f + 1.83D, dz, 0.05D);
        }
        LepGeo.beam(t, dx - 0.38D, f + 1.83D, dz, dx + 0.38D, f + 1.83D, dz, 0.05D);
        LepGeo.box(t, dx, f + 0.94D, dz + 0.02D, 0.35D, 0.89D, 0.03D);
        LepGeo.box(t, dx, f + 0.03D, dz + 0.10D, 0.40D, 0.03D, 0.12D);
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
        LepGeo.box(t, CAB_X, f + 0.23D, cz, 0.80D, 0.23D, 0.85D);        // lower panel
        LepGeo.box(t, CAB_X, f + 2.02D, cz, 0.80D, 0.15D, 0.85D);        // band above the windows
        LepGeo.box(t, CAB_X, f + 2.20D, cz, 0.87D, 0.05D, 0.92D);        // roof, right under the platform
        LepGeo.box(t, CAB_X, f, cz, 0.84D, 0.07D, 0.89D);                // floor frame (flush with lower landing at cz + 0.89D)
        LepGeo.box(t, CAB_X - 0.55D, f + 1.15D, cz, 0.26D, 0.75D, 0.84D); // back wall at the girder
        // front: two tall panes between three mullions
        for (double dz : new double[] { -0.81D, 0.0D, 0.81D }) {
            LepGeo.beam(t, CAB_X + 0.77D, f + 0.4D, cz + dz, CAB_X + 0.77D, f + 1.9D, cz + dz, 0.11D);
        }
        LepGeo.beam(t, CAB_X + 0.77D, f + 1.55D, cz - 0.81D, CAB_X + 0.77D, f + 1.55D, cz + 0.81D, 0.05D);
        // side windows frames
        for (int sz = -1; sz <= 1; sz += 2) {
            for (double dx : new double[] { -0.30D, 0.76D }) {
                LepGeo.beam(t, CAB_X + dx, f + 0.4D, cz + sz * 0.81D, CAB_X + dx, f + 1.9D, cz + sz * 0.81D, 0.11D);
            }
        }
        // door leaf standing open, hinged at the leg-side edge and swung out over the landing
        double hx = CAB_X + 0.18D - 0.38D, hz = cz + 0.90D;
        double ox = hx + 0.76D * Math.cos(Math.toRadians(75.0D)), oz = hz + 0.76D * Math.sin(Math.toRadians(75.0D));
        quad(t, hx, f + 0.05D, hz, ox, f + 0.05D, oz, ox, f + 1.83D, oz, hx, f + 1.83D, hz);
        // rigid mounting: box columns on the girder face and beams under the platform
        for (int s = -1; s <= 1; s += 2) {
            double z = cz + s * 0.65D;
            LepGeo.box(t, GX + GW + 0.08D, (f + yBot + DECK) * 0.5D, z, 0.10D, (yBot + DECK - f) * 0.5D, 0.14D);
            LepGeo.box(t, CAB_X - 0.10D, f - 0.14D, z, 0.85D, 0.10D, 0.10D);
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