package com.sovietindustry.models;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCraneRail;
import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** 3D model of the triangular-truss gantry crane with direct leg-to-bridge joints and direct leg ladder. */
@SideOnly(Side.CLIENT)
public class ModelGantryCrane {
    private static final ResourceLocation PAINT = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation DARK = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");
    private static final ResourceLocation BOX = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_box.png");

    private static final double RAIL_TOP = BlockCraneRail.HEIGHT;

    private static final double GIRDER_HALF = 1.25D;
    private static final double GIRDER_H = 0.45D;
    private static final double BASE_X = GIRDER_HALF;

    // Legs match the full width of the main bridge lower chords (±BASE_X)
    private static final double RIGID_FOOT_Z = 0.45D;
    private static final double RIGID_TOP_X = BASE_X;
    private static final double FLEX_FOOT_Z = 0.40D;
    private static final double FLEX_TOP_X = BASE_X;

    private static final double WALKWAY_HALF_W = 0.42D;
    private static final double WALKWAY_X = GIRDER_HALF + WALKWAY_HALF_W + 0.08D;

    private static final double BALCONY_DEPTH = 1.65D;

    private static double floorY(double yBot) {
        return yBot + GIRDER_H;
    }

    private static final double TRACK_FLANGE_HALF = 0.32D;
    private static final double TRACK_DROP = 0.45D;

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
            buildCabinet(height, span);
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

    private static double rigidFootX(int height) {
        return Math.max(BASE_X + 0.85D, TileEntityCraneController.rigidFootX(height));
    }

    private static double flexFootX(int height) {
        return Math.max(BASE_X + 0.55D, Math.max(2.4D, rigidFootX(height) * 0.78D));
    }

    private static double rigidTopZ(int height, double gauge) {
        double maxTopZ = Math.max(0.95D, gauge * 0.45D);
        return Math.min(maxTopZ, Math.max(1.25D, TileEntityCraneController.rigidTopZ(height)));
    }

    private static double flexTopZ(int height, double gauge) {
        double maxTopZ = Math.max(0.85D, gauge * 0.40D);
        return Math.min(maxTopZ, Math.max(1.05D, rigidTopZ(height, gauge) * 0.82D));
    }

    private static void buildPainted(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;

        double depth = TileEntityCraneController.bridgeDepth(span);
        double yBot = height - depth;
        double yTop = height;
        double yChord = yBot + GIRDER_H - 0.08D;
        int cant = TileEntityCraneController.cantilever(span);
        double base = RAIL_TOP + 0.34D;
        double rfx = rigidFootX(height);
        double rtz = rigidTopZ(height, gauge);

        // Rigid A-frame leg attached directly to the bridge lower chords (±BASE_X)
        tower(t, gauge, rfx, RIGID_FOOT_Z, RIGID_TOP_X, rtz, base, yChord,
            Math.max(4, (int) Math.round((yChord - base) / 2.1D)), 0.25D);

        // Single continuous caged ladder along the leg straight up to the main bridge walkway
        double floor = floorY(yBot);
        double ladderTopZ = directLegLadder(t, gauge, rfx, RIGID_FOOT_Z, RIGID_TOP_X, rtz, base, yChord, floor);

        // Flexible A-frame leg attached directly to the bridge lower chords (±BASE_X)
        tower(t, -gauge, flexFootX(height), FLEX_FOOT_Z, FLEX_TOP_X, flexTopZ(height, gauge), base, yChord,
            Math.max(4, (int) Math.round((yChord - base) / 2.4D)), 0.22D);

        // Main triangular bridge truss, monorail track underneath, end balconies, and side catwalk
        bridge(t, yBot, yTop, depth, gauge, cant, ladderTopZ);

        t.draw();
    }

    private static void tower(Tessellator t, double zc, double footX, double footZ, double topX, double topZ,
                              double base, double yAttach, int levels, double colTh) {
        int[][] sg = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
        double legH = yAttach - base;

        // 4 main sloped leg chords + heavy bottom bearing shoes + thick top reinforcement collars
        double collarFrac = Math.max(0.08D, Math.min(0.22D, 0.55D / Math.max(1.5D, legH)));
        double fCollar = 1.0D - collarFrac;
        double yCollar = lerp(base, yAttach, fCollar);

        for (int i = 0; i < 4; i++) {
            double bx = sg[i][0] * footX;
            double bz = zc + sg[i][1] * footZ;
            double tx = sg[i][0] * topX;
            double tz = zc + sg[i][1] * topZ;

            LepGeo.beam(t, bx, base, bz, tx, yAttach, tz, colTh);
            LepGeo.box(t, bx, base + 0.06D, bz, colTh * 1.55D, 0.09D, colTh * 1.55D);

            // Thick upper leg collar ("грубе місце") right where the leg welds into the bridge chord
            double cx = sg[i][0] * lerp(footX, topX, fCollar);
            double cz = zc + sg[i][1] * lerp(footZ, topZ, fCollar);
            LepGeo.beam(t, cx, yCollar, cz, tx, yAttach, tz, colTh * 1.55D);
            LepGeo.box(t, tx, yAttach - 0.14D, tz, colTh * 1.45D, 0.22D, colTh * 1.45D);
        }

        // Side lattice pattern matching reference: horizontal struts + parallel upward-right diagonals
        for (int sx = -1; sx <= 1; sx += 2) {
            // Bottom horizontal tie just above the bogie
            double fBot = 0.22D / Math.max(1.5D, legH);
            double yBotTie = lerp(base, yAttach, fBot);
            double xBotTie = sx * lerp(footX, topX, fBot);
            double hzBotTie = lerp(footZ, topZ, fBot);
            LepGeo.beam(t, xBotTie, yBotTie, zc - hzBotTie, xBotTie, yBotTie, zc + hzBotTie, colTh * 0.52D);

            for (int lv = 0; lv < levels; lv++) {
                double f1 = (lv == 0) ? fBot : (double) lv / levels;
                double f2 = (double) (lv + 1) / levels;
                double y1 = lerp(base, yAttach, f1);
                double y2 = lerp(base, yAttach, f2);
                double x1 = sx * lerp(footX, topX, f1);
                double x2 = sx * lerp(footX, topX, f2);
                double hz1 = lerp(footZ, topZ, f1);
                double hz2 = lerp(footZ, topZ, f2);

                // Parallel diagonal running from bottom-left (-Z) to top-right (+Z) in every panel
                LepGeo.beam(t, x1, y1, zc - hz1, x2, y2, zc + hz2, colTh * 0.44D);

                // Horizontal strut separating each panel
                if (lv + 1 < levels) {
                    LepGeo.beam(t, x2, y2, zc - hz2, x2, y2, zc + hz2, colTh * 0.52D);
                }
            }

            // Heavy longitudinal box-girder bolster directly integrated into the bridge lower chord
            LepGeo.box(t, sx * topX, yAttach - 0.12D, zc, colTh * 0.85D, 0.20D, topZ + colTh * 1.4D);
        }

        // Transverse tie beams between the two legs (at mid-height and directly inside the bridge chord)
        double fMid = 0.5D;
        double yMid = lerp(base, yAttach, fMid);
        double xMid = lerp(footX, topX, fMid);
        double hzMid = lerp(footZ, topZ, fMid);
        for (int sz = -1; sz <= 1; sz += 2) {
            LepGeo.beam(t, -xMid, yMid, zc + sz * hzMid, xMid, yMid, zc + sz * hzMid, colTh * 0.42D);
            // Heavy transverse header beam at bridge chord level (above yBot so trolley clearance is 100% open)
            LepGeo.beam(t, -topX, yAttach - 0.10D, zc + sz * topZ, topX, yAttach - 0.10D, zc + sz * topZ, colTh * 0.85D);
        }
    }

    private static double directLegLadder(Tessellator t, double zc, double footX, double footZ,
                                          double topX, double topZ, double base, double yAttach, double floor) {
        double walkOuterX = WALKWAY_X + WALKWAY_HALF_W;

        double legX0 = footX;
        double legZ0 = zc + footZ;
        double legX1 = topX;
        double legZ1 = zc + topZ;

        // Ladder runs directly along the outer (+X) face of the leg from base up to the top walkway floor
        double ladX0 = legX0 + 0.26D;
        double ladZ0 = legZ0;
        double ladX1 = walkOuterX + 0.05D;
        double ladZ1 = legZ1;
        double halfW = 0.26D;

        double climbH = floor - base;
        double dxSlope = (ladX1 - ladX0) / climbH;
        double dzSlope = (ladZ1 - ladZ0) / climbH;
        double grabH = 1.05D;
        double ladTopX = ladX1 + dxSlope * grabH;
        double ladTopZ = ladZ1 + dzSlope * grabH;

        // Ladder side stringers
        LepGeo.beam(t, ladX0, base, ladZ0 - halfW, ladTopX, floor + grabH, ladTopZ - halfW, 0.055D);
        LepGeo.beam(t, ladX0, base, ladZ0 + halfW, ladTopX, floor + grabH, ladTopZ + halfW, 0.055D);

        // Rungs & stand-off brackets anchored directly to the sloped leg column
        double legH = yAttach - base;
        for (double y = base + 0.35D; y <= floor - 0.04D; y += 0.38D) {
            double f = (y - base) / climbH;
            double lx = lerp(ladX0, ladX1, f);
            double lz = lerp(ladZ0, ladZ1, f);
            LepGeo.beam(t, lx, y, lz - halfW, lx, y, lz + halfW, 0.04D);

            if (((int) Math.round((y - base) / 0.38D)) % 4 == 0) {
                double fLeg = Math.min(1.0D, (y - base) / legH);
                double colX = lerp(legX0, legX1, fLeg);
                double colZ = lerp(legZ0, legZ1, fLeg);
                LepGeo.beam(t, colX, y, colZ - halfW * 0.6D, lx, y, lz - halfW, 0.045D);
                LepGeo.beam(t, colX, y, colZ + halfW * 0.6D, lx, y, lz + halfW, 0.045D);
            }
        }

        // Safety cage hoops & vertical guide bars ending cleanly at the catwalk handrail height
        double cageStart = Math.min(base + 2.1D, base + climbH * 0.25D);
        double cageEnd = floor + grabH;
        double cageDepth = 0.68D;
        double cageHalfZ = 0.42D;

        for (double y = cageStart; y <= cageEnd + 0.01D; y += 0.75D) {
            double f = (y - base) / climbH;
            double lx = lerp(ladX0, ladX1, f);
            double lz = lerp(ladZ0, ladZ1, f);
            LepGeo.beam(t, lx, y, lz - cageHalfZ, lx + cageDepth, y, lz - cageHalfZ, 0.032D);
            LepGeo.beam(t, lx + cageDepth, y, lz - cageHalfZ, lx + cageDepth, y, lz + cageHalfZ, 0.032D);
            LepGeo.beam(t, lx + cageDepth, y, lz + cageHalfZ, lx, y, lz + cageHalfZ, 0.032D);
        }

        double fStart = (cageStart - base) / climbH;
        double sx0 = lerp(ladX0, ladX1, fStart);
        double sz0 = lerp(ladZ0, ladZ1, fStart);

        LepGeo.beam(t, sx0 + cageDepth, cageStart, sz0, ladTopX + cageDepth, cageEnd, ladTopZ, 0.032D);
        LepGeo.beam(t, sx0 + cageDepth, cageStart, sz0 - cageHalfZ, ladTopX + cageDepth, cageEnd, ladTopZ - cageHalfZ, 0.032D);
        LepGeo.beam(t, sx0 + cageDepth, cageStart, sz0 + cageHalfZ, ladTopX + cageDepth, cageEnd, ladTopZ + cageHalfZ, 0.032D);

        return ladZ1;
    }

    private static void bridge(Tessellator t, double yBot, double yTop, double depth, double hs, int cant, double ladderTopZ) {
        double yg = yBot + GIRDER_H - 0.08D;
        double yt = yTop - 0.1D;
        double zEnd = hs + cant;
        double taper = Math.max(0.5D, (yt - yg) - 0.3D);
        double zFlat = zEnd - taper;
        double yEnd = yt - taper;
        double floor = floorY(yBot);

        int n = Math.max(4, (int) Math.round(2.0D * zFlat / depth));
        if ((n & 1) == 1) n++;
        double step = 2.0D * zFlat / n;

        girderClean(t, yBot, yg, zEnd, zFlat, step, n);

        double railHalf = zEnd - 0.25D;
        track(t, yBot, railHalf);

        LepGeo.beam(t, 0.0D, yt, -zFlat, 0.0D, yt, zFlat, 0.20D);
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.beam(t, 0.0D, yt, e * zFlat, 0.0D, yEnd, e * zEnd, 0.18D);
        }

        for (int p = -1; p <= 1; p += 2) {
            double bx = p * BASE_X;
            for (int i = 0; i < n; i++) {
                boolean up = (i & 1) == 0;
                double za = -zFlat + i * step;
                double zb = za + step;
                if (up) {
                    LepGeo.beam(t, bx, yg, za, 0.0D, yt, zb, 0.095D);
                } else {
                    LepGeo.beam(t, 0.0D, yt, za, bx, yg, zb, 0.095D);
                }
            }
            for (int e = -1; e <= 1; e += 2) {
                LepGeo.beam(t, bx, yg, e * zFlat, 0.0D, yEnd, e * zEnd, 0.095D);
            }
        }

        for (int i = 0; i <= n; i += 2) {
            frame(t, -zFlat + i * step, yg, yt);
        }
        for (int e = -1; e <= 1; e += 2) {
            frame(t, e * zEnd, yg, yEnd);
        }

        double balcIn = zEnd;
        double balcOut = zEnd + BALCONY_DEPTH;
        for (int e = -1; e <= 1; e += 2) {
            cage(t, e, yBot, balcIn, balcOut);
        }

        frontWalkway(t, yBot, floor, balcIn, ladderTopZ);
    }

    private static void girderClean(Tessellator t, double yBot, double yg, double zEnd, double zFlat, double step, int n) {
        for (int p = -1; p <= 1; p += 2) {
            double bx = p * BASE_X;
            LepGeo.beam(t, bx, yg, -zEnd, bx, yg, zEnd, 0.18D);
        }
        for (int i = 0; i <= n; i++) {
            double z = -zFlat + i * step;
            LepGeo.beam(t, -BASE_X, yg, z, BASE_X, yg, z, 0.11D);
            LepGeo.beam(t, 0.0D, yg, z, 0.0D, yBot, z, 0.08D);
        }
        for (int e = -1; e <= 1; e += 2) {
            LepGeo.beam(t, -BASE_X, yg, e * zEnd, BASE_X, yg, e * zEnd, 0.12D);
            LepGeo.beam(t, 0.0D, yg, e * zEnd, 0.0D, yBot, e * zEnd, 0.08D);
        }
    }

    private static void frontWalkway(Tessellator t, double yBot, double floor, double balcIn, double ladderZ) {
        double railTop = floor + 1.05D;
        double railMid = floor + 0.52D;
        double outerX = WALKWAY_X + WALKWAY_HALF_W;
        double innerX = BASE_X;
        double braceAnchorX = TRACK_FLANGE_HALF;
        double braceAnchorY = yBot - 0.03D;

        double gateZ0 = ladderZ - 0.36D;
        double gateZ1 = ladderZ + 0.36D;

        LepGeo.box(t, WALKWAY_X, floor - 0.03D, 0.0D, WALKWAY_HALF_W, 0.035D, balcIn);

        int count = Math.max(4, (int) Math.round((2.0D * balcIn) / 2.2D));
        double dz = (2.0D * balcIn) / count;

        for (int i = 0; i <= count; i++) {
            double z = -balcIn + i * dz;
            LepGeo.beam(t, innerX, floor - 0.06D, z, outerX, floor - 0.06D, z, 0.06D);
            LepGeo.beam(t, braceAnchorX, braceAnchorY, z, outerX - 0.06D, floor - 0.06D, z, 0.05D);

            if (z <= gateZ0 + 0.06D || z >= gateZ1 - 0.06D) {
                LepGeo.beam(t, outerX, floor, z, outerX, railTop, z, 0.045D);
            }
        }

        // Gate posts framing the top of the leg ladder
        LepGeo.beam(t, outerX, floor, gateZ0, outerX, railTop, gateZ0, 0.045D);
        LepGeo.beam(t, outerX, floor, gateZ1, outerX, railTop, gateZ1, 0.045D);

        if (gateZ0 > -balcIn) {
            LepGeo.beam(t, outerX, railTop, -balcIn, outerX, railTop, gateZ0, 0.05D);
            LepGeo.beam(t, outerX, railMid, -balcIn, outerX, railMid, gateZ0, 0.04D);
        }
        if (balcIn > gateZ1) {
            LepGeo.beam(t, outerX, railTop, gateZ1, outerX, railTop, balcIn, 0.05D);
            LepGeo.beam(t, outerX, railMid, gateZ1, outerX, railMid, balcIn, 0.04D);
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

    private static void frame(Tessellator t, double z, double yg, double apexY) {
        LepGeo.beam(t, -BASE_X, yg, z, 0.0D, apexY, z, 0.085D);
        LepGeo.beam(t, BASE_X, yg, z, 0.0D, apexY, z, 0.085D);
    }

    private static void cage(Tessellator t, int e, double yBot, double zIn, double zOut) {
        double minX = -(GIRDER_HALF + 0.25D);
        double maxX = WALKWAY_X + WALKWAY_HALF_W;
        double cx = (minX + maxX) * 0.5D;
        double hx = (maxX - minX) * 0.5D;

        double floor = floorY(yBot);
        double top = floor + 1.05D;
        double mid = floor + 0.52D;
        double cz = e * (zIn + zOut) * 0.5D;
        double hz = (zOut - zIn) * 0.5D;
        double zzIn = e * zIn;
        double zzOut = e * zOut;
        double yg = yBot + GIRDER_H - 0.08D;

        LepGeo.box(t, cx, floor - 0.03D, cz, hx, 0.035D, hz);

        double[] zs = { zzIn, zzOut };
        for (double zz : zs) {
            LepGeo.beam(t, minX, floor - 0.06D, zz, maxX, floor - 0.06D, zz, 0.065D);
        }
        double braceAnchorZ = e * (zIn - 0.5D);
        LepGeo.beam(t, -BASE_X, yg, braceAnchorZ, minX + 0.1D, floor - 0.06D, zzOut - e * 0.1D, 0.055D);
        LepGeo.beam(t, BASE_X, yg, braceAnchorZ, maxX - 0.1D, floor - 0.06D, zzOut - e * 0.1D, 0.055D);

        double[] xs = { minX, maxX };
        for (double xx : xs) {
            for (double zz : zs) {
                LepGeo.beam(t, xx, floor - 0.06D, zz, xx, top, zz, 0.05D);
            }
        }

        for (double rx : xs) {
            LepGeo.beam(t, rx, top, zzIn, rx, top, zzOut, 0.05D);
            LepGeo.beam(t, rx, mid, zzIn, rx, mid, zzOut, 0.04D);
        }

        LepGeo.beam(t, minX, top, zzOut, maxX, top, zzOut, 0.05D);
        LepGeo.beam(t, minX, mid, zzOut, maxX, mid, zzOut, 0.04D);
        LepGeo.beam(t, 0.0D, floor, zzOut, 0.0D, top, zzOut, 0.045D);

        double walkLeftEdge = WALKWAY_X - WALKWAY_HALF_W;
        LepGeo.beam(t, minX, top, zzIn, walkLeftEdge, top, zzIn, 0.05D);
        LepGeo.beam(t, minX, mid, zzIn, walkLeftEdge, mid, zzIn, 0.04D);
        LepGeo.beam(t, walkLeftEdge, floor, zzIn, walkLeftEdge, top, zzIn, 0.045D);
    }

    private static double lerp(double a, double b, double f) {
        return a + (b - a) * f;
    }

    private static void buildDark(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double rfx = rigidFootX(height);
        double ffx = flexFootX(height);

        for (int sx = -1; sx <= 1; sx += 2) {
            drawRailBogie(t, sx * rfx, gauge, 0.55D);
            drawRailBogie(t, sx * ffx, -gauge, 0.50D);
        }
        t.draw();
    }

    private static void drawRailBogie(Tessellator t, double x, double z, double halfLen) {
        LepGeo.box(t, x, RAIL_TOP + 0.22D, z, halfLen, 0.12D, 0.36D);
        for (int w = -1; w <= 1; w += 2) {
            LepGeo.box(t, x + w * (halfLen * 0.58D), RAIL_TOP + 0.11D, z, 0.14D, 0.11D, 0.22D);
        }
    }

    private static void buildCabinet(int height, int span) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double gauge = span * 0.5D;
        double yBot = height - TileEntityCraneController.bridgeDepth(span);
        double floor = floorY(yBot);
        double zEnd = gauge + TileEntityCraneController.cantilever(span);

        double cabHalfX = 0.70D;
        double cabHalfY = 0.65D;
        double cabHalfZ = 0.42D;
        double cabX = -0.55D;
        double cabZ = -(zEnd + BALCONY_DEPTH * 0.5D);

        LepGeo.box(t, cabX, floor + cabHalfY, cabZ, cabHalfX, cabHalfY, cabHalfZ);
        t.draw();
    }

    private static void drawTrolley(int height, int span, double tz) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double yBot = height - TileEntityCraneController.bridgeDepth(span);
        double yFl = yBot - TRACK_DROP;
        double cheekX = TRACK_FLANGE_HALF + 0.12D;
        for (int p = -1; p <= 1; p += 2) {
            LepGeo.box(t, p * cheekX, yFl - 0.035D, tz, 0.05D, 0.215D, 0.6D);
        }
        LepGeo.box(t, 0.0D, yFl - 0.28D, tz, cheekX + 0.05D, 0.05D, 0.6D);
        LepGeo.box(t, 0.0D, yFl - 0.55D, tz, 0.6D, 0.22D, 0.55D);
        t.draw();
    }

    private static void drawHook(int height, int span, double tz, double hookH, boolean showHook) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double yBot = height - TileEntityCraneController.bridgeDepth(span);
        double hookTop = yBot - hookH;
        double yFl = yBot - TRACK_DROP;
        double cableTop = yFl - 0.77D;
        for (int p = -1; p <= 1; p += 2) {
            for (int q = -1; q <= 1; q += 2) {
                LepGeo.box(t, p * 0.28D, yFl + 0.17D, tz + q * 0.38D, 0.1D, 0.1D, 0.1D);
            }
        }
        LepGeo.beam(t, 0.0D, cableTop, tz, 0.0D, hookTop, tz, 0.06D);
        if (showHook) {
            LepGeo.box(t, 0.0D, hookTop - 0.3D, tz, 0.24D, 0.3D, 0.24D);
            LepGeo.beam(t, 0.0D, hookTop - 0.6D, tz, 0.0D, hookTop - 0.95D, tz, 0.1D);
            LepGeo.box(t, 0.0D, hookTop - 1.0D, tz, 0.16D, 0.05D, 0.16D);
        }
        t.draw();
    }
}