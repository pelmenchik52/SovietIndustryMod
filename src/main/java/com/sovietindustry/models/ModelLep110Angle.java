package com.sovietindustry.models;

import java.util.Arrays;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.render.LepGeo;
import com.sovietindustry.tileentities.TileEntityLep110Angle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;

/**
 * Решітчаста анкерно-кутова опора 110 кВ (3 контакти) за кресленням:
 * - пропорція траверс 2.3 : 3.9 -> ARM_SHORT = 2.85D (нижня ліва та верхня), ARM_LONG = 4.85D (нижня права)
 * - прямокутна шахта охоплює обидві траверси разом із верхнім вузлом верхньої траверси.
 */
@SideOnly(Side.CLIENT)
public class ModelLep110Angle {

    public static final double EXT_H = 2.0D;
    public static final int MAX_EXT = 6;
    public static final double H_SHIFT = 3.0D;

    private static final double BASE_HALF = 2.0D;
    private static final double SHAFT_HALF = 0.56D;
    private static final double BEAM_T = 0.055D;
    private static final double ARM_Z = 0.11D;

    /** Пропорція 2.3 : 3.9 -> 2.85D : 4.85D. */
    public static final double ARM_SHORT = 2.85D;
    public static final double ARM_LONG = 4.85D;
    private static final int[][] SIGN = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };

    private static final double LOW_Y = TileEntityLep110Angle.LOW_Y + H_SHIFT;
    private static final double UP_Y = TileEntityLep110Angle.UP_Y + H_SHIFT;
    private static final double SHAFT_TOP_Y = UP_Y + 0.85D;
    private static final double TOP_Y = TileEntityLep110Angle.TOP_Y + H_SHIFT + 1.0D;

    private static final double[] DESIGN_Y = {
        0.0D, 2.0D, 4.0D, 6.0D, 8.0D, 9.8D, LOW_Y,
        (LOW_Y + UP_Y) * 0.5D, UP_Y, SHAFT_TOP_Y,
        SHAFT_TOP_Y + (TOP_Y - SHAFT_TOP_Y) * 0.35D,
        SHAFT_TOP_Y + (TOP_Y - SHAFT_TOP_Y) * 0.70D,
        TOP_Y
    };

    private static final double[] PROF_U = { 0.0D, LOW_Y, SHAFT_TOP_Y, TOP_Y };
    private static final double[] PROF_W = { BASE_HALF, SHAFT_HALF, SHAFT_HALF, 0.06D };

    private final int[] lists = new int[MAX_EXT + 1];

    public ModelLep110Angle() {
        Arrays.fill(lists, -1);
    }

    public static double extHeight(int ext) {
        return clampExt(ext) * EXT_H;
    }

    private static int clampExt(int ext) {
        return Math.max(0, Math.min(MAX_EXT, ext));
    }

    public void renderAll() {
        renderAll(0);
    }

    public void renderAll(int ext) {
        int e = clampExt(ext);
        if (lists[e] < 0) {
            lists[e] = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(lists[e], GL11.GL_COMPILE);
            build(e);
            GL11.glEndList();
        }
        GL11.glCallList(lists[e]);
    }

    private static double half(double y, int ext) {
        double u = y - ext * EXT_H;
        int i = 0;
        while (i < PROF_U.length - 2 && u > PROF_U[i + 1]) {
            i++;
        }
        double f = (u - PROF_U[i]) / (PROF_U[i + 1] - PROF_U[i]);
        return Math.max(0.05D, PROF_W[i] + (PROF_W[i + 1] - PROF_W[i]) * f);
    }

    private static double[] corner(int k, double y, int ext) {
        double hw = half(y, ext);
        return new double[] { SIGN[k & 3][0] * hw, y, SIGN[k & 3][1] * hw };
    }

    private static double legT(double y, int ext) {
        return 0.065D + 0.04D * Math.min(1.5D, half(y, ext) / BASE_HALF);
    }

    private static double[] levels(int ext) {
        double s = ext * EXT_H;
        double[] out = new double[ext + DESIGN_Y.length];
        for (int i = 0; i < ext; i++) {
            out[i] = i * EXT_H;
        }
        for (int i = 0; i < DESIGN_Y.length; i++) {
            out[ext + i] = DESIGN_Y[i] + s;
        }
        return out;
    }

    private void build(int ext) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double s = ext * EXT_H;
        double[] ys = levels(ext);

        for (int k = 0; k < 4; k++) {
            for (int i = 0; i < ys.length - 1; i++) {
                double[] a = corner(k, ys[i], ext);
                double[] b = corner(k, ys[i + 1], ext);
                LepGeo.beam(t, a[0], a[1], a[2], b[0], b[1], b[2], legT(ys[i], ext));
            }
        }

        for (int i = 1; i < ys.length; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a = corner(k, ys[i], ext);
                double[] b = corner(k + 1, ys[i], ext);
                LepGeo.beam(t, a[0], a[1], a[2], b[0], b[1], b[2], BEAM_T);
            }
        }

        for (int i = 0; i < ys.length - 1; i++) {
            for (int k = 0; k < 4; k++) {
                double[] a0 = corner(k, ys[i], ext);
                double[] b0 = corner(k + 1, ys[i], ext);
                double[] a1 = corner(k, ys[i + 1], ext);
                double[] b1 = corner(k + 1, ys[i + 1], ext);
                LepGeo.beam(t, a0[0], a0[1], a0[2], b1[0], b1[1], b1[2], BEAM_T);
                LepGeo.beam(t, b0[0], b0[1], b0[2], a1[0], a1[1], a1[2], BEAM_T);
                if (half(ys[i], ext) > 1.05D) {
                    LepGeo.beam(t,
                        (a0[0] + a1[0]) * 0.5D, (a0[1] + a1[1]) * 0.5D, (a0[2] + a1[2]) * 0.5D,
                        (b0[0] + b1[0]) * 0.5D, (b0[1] + b1[1]) * 0.5D, (b0[2] + b1[2]) * 0.5D, BEAM_T);
                }
            }
        }

        // нижня ліва і верхня однакові (ARM_SHORT = 2.85D), нижня права довша (ARM_LONG = 4.85D)
        double lowY = LOW_Y + s;
        double upY = UP_Y + s;
        arm(t, ARM_LONG, lowY, lowY + 0.92D, ext);
        arm(t, -ARM_SHORT, lowY, lowY + 0.72D, ext);
        arm(t, -ARM_SHORT, upY, SHAFT_TOP_Y + s, ext);

        double top = TOP_Y + s;
        LepGeo.beam(t, 0.0D, top, 0.0D, 0.0D, top + 0.65D, 0.0D, 0.055D);
        LepGeo.beam(t, -0.24D, top + 0.50D, 0.0D, 0.24D, top + 0.50D, 0.0D, BEAM_T);

        t.draw();
    }

    private void arm(Tessellator t, double tipX, double armY, double rootTop, int ext) {
        double sgn = Math.signum(tipX);
        double shaftX = sgn * Math.max(0.12D, half(armY, ext));
        double tipTop = armY + 0.06D;

        for (int s = -1; s <= 1; s += 2) {
            double z = s * ARM_Z;
            LepGeo.beam(t, 0.0D, armY, z, tipX, armY, z, BEAM_T * 1.15D);
            LepGeo.beam(t, shaftX, rootTop, z, tipX, tipTop, z, BEAM_T * 1.15D);
            double midX = shaftX + (tipX - shaftX) * 0.52D;
            double midTop = rootTop + (tipTop - rootTop) * 0.52D;
            LepGeo.beam(t, midX, armY, z, midX, midTop, z, BEAM_T * 0.9D);
            LepGeo.beam(t, shaftX, armY, z, midX, midTop, z, BEAM_T * 0.9D);
            LepGeo.beam(t, midX, midTop, z, tipX, armY, z, BEAM_T * 0.9D);
        }

        LepGeo.beam(t, tipX, armY, -ARM_Z, tipX, armY, ARM_Z, BEAM_T * 1.1D);
        LepGeo.beam(t, shaftX, armY, -ARM_Z, shaftX, armY, ARM_Z, BEAM_T);
        LepGeo.beam(t, shaftX, rootTop, -ARM_Z, shaftX, rootTop, ARM_Z, BEAM_T);

        LepGeo.beam(t, tipX, armY + 0.02D, 0.0D, tipX, armY - TileEntityLep110Angle.MOUNT_DROP, 0.0D, 0.06D);
    }
}