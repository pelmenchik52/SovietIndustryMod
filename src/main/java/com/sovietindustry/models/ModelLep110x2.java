package com.sovietindustry.models;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.Lep110x2;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * 6-контактна опора 110 кВ (У110-2):
 * - висота збільшена на +1.0 блок (H_SHIFT = 1.0D)
 * - класична 4-нога пірамідальна опора У110-2 з прямокутною шахтою на всі 3 траверси
 * - пропорція траверс із простої проміжної опори (Lep110x2.ARM_LEN[a] + 0.5D).
 */
@SideOnly(Side.CLIENT)
public class ModelLep110x2 {

    private static final ResourceLocation ATLAS =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep110_single.png");
    private static final ResourceLocation LATTICE_STEEL =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final double TEX = 128.0D;

    private static final double[] STEEL = { 64.0D, 4.0D, 80.0D, 12.0D };
    private static final double[] STEEL_DARK = { 0.0D, 84.0D, 16.0D, 92.0D };
    private static final double[] GLASS = { 64.0D, 50.0D, 80.0D, 54.0D };
    private static final double[] CAP = { 96.0D, 48.0D, 112.0D, 56.0D };

    private static final double ARM_Z = 0.12D;
    private static final int[][] SIGN = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };

    public static final double EXT_H = 2.4D;
    public static final int MAX_EXT = 6;
    public static final double H_SHIFT = 1.0D;

    private static final double LAT_BASE_HALF = 2.15D;
    private static final double LAT_BEAM_T = 0.06D;

    private static final double[] ARM_Y_SHIFTED = {
        Lep110x2.ARM_Y[0] + H_SHIFT,
        Lep110x2.ARM_Y[1] + H_SHIFT,
        Lep110x2.ARM_Y[2] + H_SHIFT
    };
    private static final double GROUND_Y_SHIFTED = Lep110x2.GROUND_Y + H_SHIFT;
    private static final double SHAFT_TOP_Y = ARM_Y_SHIFTED[0] + 0.85D;
    private static final double SPIRE_TOP_Y = 16.2D + H_SHIFT;

    /**
     * Профіль класичної У110-2:
     * основа (2.15) -> паралельна прямокутна шахта від нижньої траверси до верхнього вузла верхньої траверси
     * (0.58 -> 0.58 -> 0.58 -> 0.58) -> гострий трикутний шпиль (0.28 -> 0.06).
     */
    private static final double[] LAT_W = { LAT_BASE_HALF, 0.58D, 0.58D, 0.58D, 0.58D, 0.28D, 0.06D };

    /** Довжина траверс із простої проміжної опори (Lep110x2.ARM_LEN[a] + 0.5D). */
    public static final double[] LAT_ARM_LEN = {
        Lep110x2.ARM_LEN[0] + 0.5D,
        Lep110x2.ARM_LEN[1] + 0.5D,
        Lep110x2.ARM_LEN[2] + 0.5D
    };

    public static double extHeight(int ext) {
        return clampExt(ext) * EXT_H;
    }

    private static int clampExt(int ext) {
        return Math.max(0, Math.min(MAX_EXT, ext));
    }

    private static final double APEX_RISE = 0.85D;
    private static final double POLE_TOP = ARM_Y_SHIFTED[0] + APEX_RISE;
    private static final double MAST_TOP = SPIRE_TOP_Y;

    private final boolean angle;
    private final int[] lists = new int[MAX_EXT + 1];

    public ModelLep110x2(boolean angle) {
        this.angle = angle;
        java.util.Arrays.fill(lists, -1);
    }

    public void renderAll() {
        renderAll(0);
    }

    public void renderAll(int ext) {
        int e = angle ? clampExt(ext) : 0;
        if (lists[e] < 0) {
            lists[e] = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(lists[e], GL11.GL_COMPILE);
            build(e);
            GL11.glEndList();
        }
        Minecraft.getMinecraft().renderEngine.bindTexture(angle ? LATTICE_STEEL : ATLAS);
        GL11.glCallList(lists[e]);
    }

    private void build(int ext) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        if (angle) {
            buildLattice(t, ext);
        } else {
            buildConcretePole(t);
            buildMast(t);
            buildPoleSteel(t);
            buildInsulators(t);
        }
        t.draw();
    }

    private double w(double y) {
        double scaledY = y * (Lep110x2.ARM_Y[0] + APEX_RISE) / POLE_TOP;
        return Lep110x2.legHalf(scaledY, angle);
    }

    private static void sb(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL, TEX);
    }

    private static void sd(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL_DARK, TEX);
    }

    private static void lb(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, double th) {
        LepGeo.beam(t, x1, y1, z1, x2, y2, z2, th);
    }

    // ------------------------------------------------------------ класична 4-нога анкерно-кутова У110-2

    private static double[] latU() {
        return new double[] {
            0.0D,
            ARM_Y_SHIFTED[2],
            ARM_Y_SHIFTED[1],
            ARM_Y_SHIFTED[0],
            SHAFT_TOP_Y,
            (SHAFT_TOP_Y + SPIRE_TOP_Y) * 0.5D,
            SPIRE_TOP_Y
        };
    }

    private static double latHalf(double y, int ext) {
        double u = y - ext * EXT_H;
        double[] us = latU();
        int i = 0;
        while (i < us.length - 2 && u > us[i + 1]) {
            i++;
        }
        double f = (u - us[i]) / (us[i + 1] - us[i]);
        return Math.max(0.05D, LAT_W[i] + (LAT_W[i + 1] - LAT_W[i]) * f);
    }

    private static double[] latCorner(int k, double y, int ext) {
        double hw = latHalf(y, ext);
        return new double[] { SIGN[k & 3][0] * hw, y, SIGN[k & 3][1] * hw };
    }

    private static double latLegT(double y, int ext) {
        return 0.07D + 0.045D * Math.min(1.5D, latHalf(y, ext) / LAT_BASE_HALF);
    }

    private static double[] latLevels(int ext) {
        double s = ext * EXT_H;
        double h = ARM_Y_SHIFTED[2];
        int n = Math.max(4, (int) Math.round(h / 1.9D));
        double[] wt = new double[n];
        double sum = 0.0D;
        for (int i = 0; i < n; i++) {
            wt[i] = 1.0D + 0.45D * (n - 1 - i) / (n - 1);
            sum += wt[i];
        }
        double[] design = new double[n + 8];
        double y = 0.0D;
        design[0] = 0.0D;
        for (int i = 0; i < n; i++) {
            y += h * wt[i] / sum;
            design[i + 1] = y;
        }
        design[n] = h;
        int k = n + 1;
        design[k++] = (ARM_Y_SHIFTED[2] + ARM_Y_SHIFTED[1]) * 0.5D;
        design[k++] = ARM_Y_SHIFTED[1];
        design[k++] = (ARM_Y_SHIFTED[1] + ARM_Y_SHIFTED[0]) * 0.5D;
        design[k++] = ARM_Y_SHIFTED[0];
        design[k++] = SHAFT_TOP_Y;
        design[k++] = (SHAFT_TOP_Y + SPIRE_TOP_Y) * 0.5D;
        design[k] = SPIRE_TOP_Y;

        double[] out = new double[ext + design.length];
        for (int i = 0; i < ext; i++) {
            out[i] = i * EXT_H;
        }
        for (int i = 0; i < design.length; i++) {
            out[ext + i] = design[i] + s;
        }
        return out;
    }

    private void buildLattice(Tessellator t, int ext) {
        double s = ext * EXT_H;
        double[] ys = latLevels(ext);

        // 4 сталеві ноги без бетонних прокладок
        for (int k = 0; k < 4; k++) {
            for (int i = 0; i < ys.length - 1; i++) {
                double[] a = latCorner(k, ys[i], ext);
                double[] b = latCorner(k, ys[i + 1], ext);
                lb(t, a[0], a[1], a[2], b[0], b[1], b[2], latLegT(ys[i], ext));
            }
        }

        // горизонтальні пояси
        for (int i = 1; i < ys.length; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a = latCorner(k, ys[i], ext);
                double[] b = latCorner(k + 1, ys[i], ext);
                lb(t, a[0], a[1], a[2], b[0], b[1], b[2], LAT_BEAM_T);
            }
        }

        // хрести решітки стовбура
        for (int i = 0; i < ys.length - 1; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a0 = latCorner(k, ys[i], ext);
                double[] b0 = latCorner(k + 1, ys[i], ext);
                double[] a1 = latCorner(k, ys[i + 1], ext);
                double[] b1 = latCorner(k + 1, ys[i + 1], ext);
                lb(t, a0[0], a0[1], a0[2], b1[0], b1[1], b1[2], LAT_BEAM_T);
                lb(t, b0[0], b0[1], b0[2], a1[0], a1[1], a1[2], LAT_BEAM_T);
                if (latHalf(ys[i], ext) > 1.15D) {
                    lb(t,
                        (a0[0] + a1[0]) * 0.5D, (a0[1] + a1[1]) * 0.5D, (a0[2] + a1[2]) * 0.5D,
                        (b0[0] + b1[0]) * 0.5D, (b0[1] + b1[1]) * 0.5D, (b0[2] + b1[2]) * 0.5D, LAT_BEAM_T);
                }
            }
        }

        // три пари траверс із прямокутної шахти (верхній корінь верхньої траверси на SHAFT_TOP_Y + s)
        for (int a = 0; a < 3; a++) {
            double armY = ARM_Y_SHIFTED[a] + s;
            double len = LAT_ARM_LEN[a];
            double hw = latHalf(armY, ext);
            double rootTop = (a == 0) ? (SHAFT_TOP_Y + s) : (armY + 0.52D + 0.08D * len);

            for (int k = 0; k < 4; k++) {
                double[] c0 = latCorner(k, rootTop, ext);
                double[] c1 = latCorner(k + 1, rootTop, ext);
                lb(t, c0[0], c0[1], c0[2], c1[0], c1[1], c1[2], LAT_BEAM_T * 1.1D);
            }
            for (int side = -1; side <= 1; side += 2) {
                double z = side * ARM_Z;
                lb(t, -len, armY, z, len, armY, z, LAT_BEAM_T * 1.15D);
            }

            latticeWing(t, len, armY, rootTop, hw);
            latticeWing(t, -len, armY, rootTop, hw);
        }

        // гострий шпиль на вершині трикутної голови
        lb(t, 0.0D, SPIRE_TOP_Y + s, 0.0D, 0.0D, GROUND_Y_SHIFTED + 0.15D + s, 0.0D, 0.055D);
        lb(t, -0.24D, GROUND_Y_SHIFTED - 0.10D + s, 0.0D, 0.24D, GROUND_Y_SHIFTED - 0.10D + s, 0.0D, LAT_BEAM_T);
    }

    private void latticeWing(Tessellator t, double tipX, double armY, double rootTop, double hw) {
        double sgn = Math.signum(tipX);
        double shaftX = sgn * hw;
        double tipTop = armY + 0.07D;

        for (int s = -1; s <= 1; s += 2) {
            double z = s * ARM_Z;
            lb(t, shaftX, rootTop, z, tipX, tipTop, z, LAT_BEAM_T * 1.15D);
            double midX = shaftX + (tipX - shaftX) * 0.52D;
            double midTop = rootTop + (tipTop - rootTop) * 0.52D;
            lb(t, midX, armY, z, midX, midTop, z, LAT_BEAM_T * 0.9D);
            lb(t, shaftX, armY, z, midX, midTop, z, LAT_BEAM_T * 0.9D);
            lb(t, midX, midTop, z, tipX, armY, z, LAT_BEAM_T * 0.9D);
        }

        lb(t, tipX, armY, -ARM_Z * 1.3D, tipX, armY, ARM_Z * 1.3D, LAT_BEAM_T * 1.2D);
        lb(t, shaftX, armY, -ARM_Z, shaftX, armY, ARM_Z, LAT_BEAM_T);
        lb(t, shaftX, rootTop, -ARM_Z, shaftX, rootTop, ARM_Z, LAT_BEAM_T);

        lb(t, tipX, armY, 0.0D, tipX, armY - Lep110x2.TENSION_DROP, 0.0D, 0.07D);
    }

    // ------------------------------------------------------------ проміжна 6-контактна опора (+1 блок висоти)

    private void buildConcretePole(Tessellator t) {
        for (double y0 = 0.0D; y0 < POLE_TOP - 1.0E-6D; y0 += 1.0D) {
            int i = (int) y0;
            double y1 = Math.min(POLE_TOP, y0 + 1.0D);
            double r0 = w(y0);
            double r1 = w(y1);
            double v = 16.0D * (i % 3);
            double vh = v + 16.0D * (y1 - y0);
            for (int k = 0; k < 4; k++) {
                int[] s0 = SIGN[k];
                int[] s1 = SIGN[(k + 1) & 3];
                double u = 16.0D * ((k + i) & 3);
                t.setNormal((s0[0] + s1[0]) * 0.5F, 0.15F, (s0[1] + s1[1]) * 0.5F);
                quad(t,
                    s0[0] * r0, y0, s0[1] * r0,
                    s0[0] * r1, y1, s0[1] * r1,
                    s1[0] * r1, y1, s1[1] * r1,
                    s1[0] * r0, y0, s1[1] * r0,
                    u, v, u + 16.0D, vh);
            }
        }

        double rt = w(POLE_TOP);
        t.setNormal(0.0F, 1.0F, 0.0F);
        quad(t, -rt, POLE_TOP, -rt, -rt, POLE_TOP, rt, rt, POLE_TOP, rt, rt, POLE_TOP, -rt, 0.0D, 0.0D, 16.0D, 16.0D);

        squareBlock(t, 7.0D / 16.0D, 0.0D, 8.0D / 16.0D,
            14.0D, 62.0D, 28.0D, 70.0D, 14.0D, 48.0D, 28.0D, 62.0D);
        squareBlock(t, 6.0D / 16.0D, 8.0D / 16.0D, 10.0D / 16.0D,
            12.0D, 76.0D, 24.0D, 78.0D, 12.0D, 64.0D, 24.0D, 76.0D);
    }

    private static void squareBlock(Tessellator t, double h, double y0, double y1,
                                    double su0, double sv0, double su1, double sv1,
                                    double tu0, double tv0, double tu1, double tv1) {
        for (int k = 0; k < 4; k++) {
            int[] a = SIGN[k];
            int[] b = SIGN[(k + 1) & 3];
            t.setNormal((a[0] + b[0]) * 0.5F, 0.0F, (a[1] + b[1]) * 0.5F);
            quad(t,
                a[0] * h, y0, a[1] * h,
                a[0] * h, y1, a[1] * h,
                b[0] * h, y1, b[1] * h,
                b[0] * h, y0, b[1] * h,
                su0, sv0, su1, sv1);
        }
        t.setNormal(0.0F, 1.0F, 0.0F);
        quad(t, -h, y1, -h, -h, y1, h, h, y1, h, h, y1, -h, tu0, tv0, tu1, tv1);
    }

    private static void quad(Tessellator t,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3,
                             double u0, double v0, double u1, double v1) {
        t.addVertexWithUV(x0, y0, z0, (u0 + 0.05D) / TEX, (v1 - 0.05D) / TEX);
        t.addVertexWithUV(x1, y1, z1, (u0 + 0.05D) / TEX, (v0 + 0.05D) / TEX);
        t.addVertexWithUV(x2, y2, z2, (u1 - 0.05D) / TEX, (v0 + 0.05D) / TEX);
        t.addVertexWithUV(x3, y3, z3, (u1 - 0.05D) / TEX, (v1 - 0.05D) / TEX);
    }

    private void buildMast(Tessellator t) {
        double[] lv = { POLE_TOP, POLE_TOP + 0.60D, POLE_TOP + 1.20D, MAST_TOP };
        double[] hw = { 0.16D, 0.13D, 0.10D, 0.07D };
        for (int i = 0; i < lv.length - 1; i++) {
            for (int k = 0; k < 4; k++) {
                int[] s0 = SIGN[k];
                int[] s1 = SIGN[(k + 1) & 3];
                sb(t, s0[0] * hw[i], lv[i], s0[1] * hw[i], s0[0] * hw[i + 1], lv[i + 1], s0[1] * hw[i + 1], 0.05D);
                sd(t, s0[0] * hw[i], lv[i], s0[1] * hw[i], s1[0] * hw[i + 1], lv[i + 1], s1[1] * hw[i + 1], 0.03D);
                sd(t, s1[0] * hw[i], lv[i], s1[1] * hw[i], s0[0] * hw[i + 1], lv[i + 1], s0[1] * hw[i + 1], 0.03D);
            }
        }
        for (int i = 0; i < lv.length; i++) {
            for (int k = 0; k < 4; k++) {
                int[] s0 = SIGN[k];
                int[] s1 = SIGN[(k + 1) & 3];
                sd(t, s0[0] * hw[i], lv[i], s0[1] * hw[i], s1[0] * hw[i], lv[i], s1[1] * hw[i], 0.035D);
            }
        }
        sb(t, 0.0D, MAST_TOP, 0.0D, 0.0D, GROUND_Y_SHIFTED + 0.1D, 0.0D, 0.05D);
        sb(t, -0.25D, GROUND_Y_SHIFTED - 0.12D, 0.0D, 0.25D, GROUND_Y_SHIFTED - 0.12D, 0.0D, 0.05D);
    }

    private void buildPoleSteel(Tessellator t) {
        for (int a = 0; a < 3; a++) {
            double armY = ARM_Y_SHIFTED[a];
            double apexY = armY + APEX_RISE;
            poleArm(t, Lep110x2.ARM_LEN[a], armY, apexY);
            poleArm(t, -Lep110x2.ARM_LEN[a], armY, apexY);
            double r = w(armY) + 0.05D;
            LepGeo.boxUV(t, 0.0D, armY, 0.0D, r, 0.08D, r, STEEL, TEX);
        }
    }

    private void poleArm(Tessellator t, double tipX, double y, double apexY) {
        double sgn = Math.signum(tipX);
        double root = sgn * w(y);
        double apex = sgn * Math.max(0.05D, w(apexY));
        for (int s = -1; s <= 1; s += 2) {
            double z = s * 0.10D;
            sb(t, root, y, z, tipX, y, z, 0.07D);
            sd(t, tipX, y + 0.04D, z, apex, apexY, s * 0.04D, 0.045D);
            sd(t, root, y - 0.55D, z, tipX * 0.45D, y, z, 0.05D);
        }
        for (double f : new double[] { 0.35D, 0.70D, 1.0D }) {
            sd(t, tipX * f, y, -0.10D, tipX * f, y, 0.10D, 0.05D);
        }
        LepGeo.boxUV(t, apex, apexY, 0.0D, 0.07D, 0.05D, 0.07D, STEEL, TEX);
        sb(t, tipX, y, 0.0D, tipX, y - 0.10D, 0.0D, 0.07D);
    }

    private void buildInsulators(Tessellator t) {
        for (int a = 0; a < 3; a++) {
            double armY = ARM_Y_SHIFTED[a];
            double top = armY - 0.10D;
            double bottom = armY - Lep110x2.SUSPENSION_DROP;
            hangString(t, Lep110x2.ARM_LEN[a], top, bottom);
            hangString(t, -Lep110x2.ARM_LEN[a], top, bottom);
        }
    }

    private static void hangString(Tessellator t, double x, double top, double bottom) {
        double len = top - bottom;
        LepGeo.beamUV(t, x, top, 0.0D, x, bottom, 0.0D, 0.07D, CAP, TEX);
        for (int k = 0; k < 8; k++) {
            double c = 0.14D + k * ((len - 0.28D) / 7.0D);
            LepGeo.boxUV(t, x, top - c, 0.0D, 0.15D, 0.03D, 0.15D, GLASS, TEX);
        }
        LepGeo.beamUV(t, x, top, 0.0D, x, top - 0.12D, 0.0D, 0.14D, CAP, TEX);
        LepGeo.beamUV(t, x, bottom + 0.10D, 0.0D, x, bottom, 0.0D, 0.14D, CAP, TEX);
    }
}