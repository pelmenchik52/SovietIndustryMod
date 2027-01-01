package com.sovietindustry.render;

import java.util.Arrays;
import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityFlexMast;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Lattice tower on a concrete footing. Uses the contact mast texture. */
@SideOnly(Side.CLIENT)
public class RenderFlexMast extends TileEntitySpecialRenderer {
    private static final double[] CONCRETE = RenderContactMast.CONCRETE;
    private static final double[] STEEL = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    private static final double FOOT = 0.5D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityFlexMast m = (TileEntityFlexMast) te;
        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-m.angle, 0.0F, 1.0F, 0.0F);
        draw(m.mastHeight, m.feederY, m.feederFace, m.fixators);
        GL11.glPopMatrix();

        LepWireRenderer.render(m, x, y, z);
    }

    static void draw(int height, double feederY, int feederFace, int[] fixators) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        List<Object> key = DisplayLists.key("flexMast", height, feederY, feederFace, Arrays.toString(fixators));
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            build(height, feederY, feederFace, fixators);
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static double half(double y, double top) {
        return 0.42D - 0.24D * (y - FOOT) / (top - FOOT);
    }

    private static void beam(Tessellator t, double x1, double y1, double z1,
                             double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL, ATLAS);
    }

    private static void build(int top, double feederY, int feederFace, int[] fixators) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        LepGeo.boxUV(t, 0, FOOT / 2.0D, 0, 0.49D, FOOT / 2.0D, 0.49D, CONCRETE, ATLAS);

        // four legs, then horizontal rings and crossed braces on every face
        double[][] corners = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
        double h0 = half(FOOT, top), h1 = half(top, top);
        for (double[] c : corners) {
            beam(t, c[0] * h0, FOOT, c[1] * h0, c[0] * h1, top, c[1] * h1, 0.07D);
        }
        int sections = (int) Math.round((top - FOOT) / 0.8D);
        double step = (top - FOOT) / sections;
        for (int i = 0; i < sections; i++) {
            double lo = FOOT + i * step, hi = lo + step;
            double a = half(lo, top), b = half(hi, top);
            for (int k = 0; k < 4; k++) {
                double[] p = corners[k], q = corners[(k + 1) & 3];
                beam(t, p[0] * b, hi, p[1] * b, q[0] * b, hi, q[1] * b, 0.035D);
                beam(t, p[0] * a, lo, p[1] * a, q[0] * b, hi, q[1] * b, 0.03D);
                beam(t, q[0] * a, lo, q[1] * a, p[0] * b, hi, p[1] * b, 0.03D);
            }
        }

        // fixators: a cross bar on the face and a lug
        for (int code : fixators) {
            double y = code / 4 / 100.0D;
            int face = code % 4;
            double h = half(y, top);
            faceBeam(t, face, h, y, -h, h, y, h, 0.09D);
            faceBeam(t, face, h, y, 0, h + 0.22D, y, 0, 0.06D);
        }

        // side crossarm of the feeder with its brace and hanging insulator
        if (feederY >= 0.0D) {
            double fx = TileEntityFlexMast.FEEDER_REACH, fy = feederY;
            double arm = fy + 0.75D;
            faceBeam(t, feederFace, half(arm, top), arm, 0, fx + 0.06D, arm, 0, 0.08D);
            faceBeam(t, feederFace, half(arm - 0.7D, top), arm - 0.7D, 0, fx * 0.6D, arm, 0, 0.05D);
            faceBeam(t, feederFace, fx, arm, 0, fx, fy, 0, 0.04D);
            double[] p = TileEntityFlexMast.onFace(feederFace, fx, 0.0D);
            for (int i = 0; i < 4; i++) {
                double y = fy + 0.1D + i * 0.14D;
                LepGeo.boxUV(t, p[0], y, p[1], 0.095D, 0.045D, 0.095D, PORCELAIN, ATLAS);
            }
        }
        t.draw();
    }

    /** A beam given in the coordinates of one face: r outward, y up, s sideways. */
    private static void faceBeam(Tessellator t, int face, double r1, double y1, double s1,
                                 double r2, double y2, double s2, double th) {
        double[] a = TileEntityFlexMast.onFace(face, r1, s1);
        double[] b = TileEntityFlexMast.onFace(face, r2, s2);
        beam(t, a[0], y1, a[1], b[0], y2, b[1], th);
    }
}
