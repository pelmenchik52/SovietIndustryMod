package com.sovietindustry.render;

import java.util.Arrays;
import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityFlexMast;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Lattice tower on a concrete footing, in the steel of the 110 kV angle tower, with headspan cables. */
@SideOnly(Side.CLIENT)
public class RenderFlexMast extends TileEntitySpecialRenderer {
    private static final double[] CONCRETE = RenderContactMast.CONCRETE;
    private static final ResourceLocation STEEL_TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final double[] STEEL = { 0.0D, 0.0D, 16.0D, 16.0D };
    private static final double STEEL_ATLAS = 16.0D;
    /** Dark column of the contact mast texture. */
    private static final double[] CABLE = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    private static final double FOOT = 0.5D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityFlexMast m = (TileEntityFlexMast) te;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-m.angle, 0.0F, 1.0F, 0.0F);
        draw(m.mastHeight, m.feederY, m.feederFace, m.fixators);
        GL11.glPopMatrix();

        // each pair of towers is drawn once
        if (m.hasSpan && (m.xCoord < m.spanX || m.xCoord == m.spanX
            && (m.zCoord < m.spanZ || m.zCoord == m.spanZ && m.yCoord < m.spanY))) {
            bindTexture(RenderContactMast.TEXTURE);
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            drawSpan(m);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }

        LepWireRenderer.render(m, x, y, z);
    }

    static void draw(int height, double feederY, int feederFace, int[] fixators) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Minecraft mc = Minecraft.getMinecraft();
        // pass 0 is steel, pass 1 is concrete and porcelain from the other texture
        for (int pass = 0; pass < 2; pass++) {
            mc.getTextureManager().bindTexture(pass == 0 ? STEEL_TEXTURE : RenderContactMast.TEXTURE);
            List<Object> key = DisplayLists.key("flexMast", pass, height, feederY, feederFace,
                Arrays.toString(fixators));
            if (!DisplayLists.call(key)) {
                DisplayLists.begin(key);
                if (pass == 0) buildSteel(height, feederY, feederFace, fixators);
                else buildOther(feederY, feederFace);
                DisplayLists.end(key);
            }
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static double half(double y, double top) {
        return 0.42D - 0.24D * (y - FOOT) / (top - FOOT);
    }

    private static void beam(Tessellator t, double x1, double y1, double z1,
                             double x2, double y2, double z2, double th) {
        LepGeo.beamUV(t, x1, y1, z1, x2, y2, z2, th, STEEL, STEEL_ATLAS);
    }

    private static void buildSteel(int top, double feederY, int feederFace, int[] fixators) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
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

        // fixators: a clamp on the face, a long registration arm with its tie and the wire clip
        for (int code : fixators) {
            double y = code / 4 / 100.0D;
            int face = code % 4;
            double h = half(y, top), end = h + 0.95D;
            faceBeam(t, face, h, y, -h, h, y, h, 0.09D);
            faceBeam(t, face, h, y, 0, end, y - 0.12D, 0, 0.05D);
            faceBeam(t, face, h, y + 0.35D, 0, h + 0.65D, y - 0.08D, 0, 0.025D);
            faceBeam(t, face, end, y - 0.08D, 0, end, y - 0.25D, 0, 0.07D);
        }

        // side crossarm of the feeder with its brace and hanging insulator
        if (feederY >= 0.0D) {
            double fx = TileEntityFlexMast.FEEDER_REACH, fy = feederY;
            double arm = fy + 0.75D;
            faceBeam(t, feederFace, half(arm, top), arm, 0, fx + 0.06D, arm, 0, 0.08D);
            faceBeam(t, feederFace, half(arm - 0.7D, top), arm - 0.7D, 0, fx * 0.6D, arm, 0, 0.05D);
            faceBeam(t, feederFace, fx, arm, 0, fx, fy, 0, 0.04D);
        }
        t.draw();
    }

    private static void buildOther(double feederY, int feederFace) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        LepGeo.boxUV(t, 0, FOOT / 2.0D, 0, 0.49D, FOOT / 2.0D, 0.49D, CONCRETE, ATLAS);
        if (feederY >= 0.0D) {
            double[] p = TileEntityFlexMast.onFace(feederFace, TileEntityFlexMast.FEEDER_REACH, 0.0D);
            for (int i = 0; i < 4; i++) {
                double y = feederY + 0.1D + i * 0.14D;
                LepGeo.boxUV(t, p[0], y, p[1], 0.095D, 0.045D, 0.095D, PORCELAIN, ATLAS);
            }
        }
        t.draw();
    }

    /**
     * Headspan from this tower to the opposite one: a sagging carrying cable between the tops,
     * two taut fixing cables and insulators at both ends; droppers belong to the hangers. Origin is this tower's base centre.
     */
    private static void drawSpan(TileEntityFlexMast m) {
        double dx = m.spanX - m.xCoord, dz = m.spanZ - m.zCoord;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0D) return;
        double ux = dx / len, uz = dz / len;
        double low = m.spanHeight - m.yCoord;
        double up = m.spanUpper - m.yCoord;

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        int n = (int) Math.max(8.0D, Math.ceil(len));
        double[] prev = null;
        for (int i = 0; i <= n; i++) {
            double[] p = carrying(m, ux, uz, len, (double) i / n);
            if (prev != null) cable(t, prev, p, 0.05D, CABLE);
            prev = p;
        }
        // insulator strings at both ends of the carrying cable, along its slope
        double step = 0.14D / (len - 0.4D);
        for (int i = 0; i < 4; i++) {
            double f = 0.35D / (len - 0.4D) + i * step;
            cable(t, carrying(m, ux, uz, len, f), carrying(m, ux, uz, len, f + step * 0.57D), 0.17D, PORCELAIN);
            cable(t, carrying(m, ux, uz, len, 1.0D - f), carrying(m, ux, uz, len, 1.0D - f - step * 0.57D),
                0.17D, PORCELAIN);
        }
        for (double y : new double[] { low, up }) {
            double ra = half(y, m.mastHeight);
            double rb = len - half(y - (m.spanY - m.yCoord), m.spanMastHeight);
            cable(t, new double[] { ux * ra, y, uz * ra }, new double[] { ux * rb, y, uz * rb }, 0.04D, CABLE);
            insulators(t, ux, uz, ra + 0.35D, y);
            insulators(t, ux, uz, rb - 0.85D, y);
        }
        t.draw();
    }

    /** Point of the carrying cable, from face to face, not from centre to centre. */
    private static double[] carrying(TileEntityFlexMast m, double ux, double uz, double len, double f) {
        double r = 0.2D + f * (len - 0.4D);
        return new double[] { ux * r, m.carryingY(f) - m.yCoord, uz * r };
    }

    private static void insulators(Tessellator t, double ux, double uz, double from, double y) {
        for (int i = 0; i < 4; i++) {
            double a = from + i * 0.14D, b = a + 0.08D;
            cable(t, new double[] { ux * a, y, uz * a }, new double[] { ux * b, y, uz * b }, 0.17D, PORCELAIN);
        }
    }

    private static void cable(Tessellator t, double[] a, double[] b, double th, double[] uv) {
        LepGeo.beamUV(t, a[0], a[1], a[2], b[0], b[1], b[2], th, uv, ATLAS);
    }

    /** A beam given in the coordinates of one face: r outward, y up, s sideways. */
    private static void faceBeam(Tessellator t, int face, double r1, double y1, double s1,
                                 double r2, double y2, double s2, double th) {
        double[] a = TileEntityFlexMast.onFace(face, r1, s1);
        double[] b = TileEntityFlexMast.onFace(face, r2, s2);
        beam(t, a[0], y1, a[1], b[0], y2, b[1], th);
    }
}
