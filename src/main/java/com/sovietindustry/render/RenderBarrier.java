package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityBarrier;
import com.sovietindustry.tileentities.TileEntityBarrierLeft;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Draws the ASh-06 barrier: motor drive, forked arm with red weights, 6 block boom and lamp mast. */
@SideOnly(Side.CLIENT)
public class RenderBarrier extends TileEntitySpecialRenderer {
    static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/barrier.png");

    private static final double PIVOT_Y = 1.4D;
    private static final double BOOM_LENGTH = 6.0D;
    private static final double RAISED_DEGREES = 85.0D;
    private static final double LAMP_X = 0.6D;
    private static final double LAMP_Y = 2.9D;
    private static final double ATLAS = 512.0D;
    private static final int DISC_SIDES = 32;
    /** The lamp mast stands in front of the drive, clear of the moving weights. */
    private static final double MAST_Z = 0.55D;

    // texture areas: u0, v0, u1, v1
    private static final double[] STRIPES = { 0, 0, 510, 16 };
    private static final double[] METAL = { 1, 33, 31, 63 };
    private static final double[] DARK = { 33, 33, 63, 63 };
    private static final double[] LENS_OFF = { 65, 33, 95, 63 };
    private static final double[] LENS_ON = { 97, 33, 127, 63 };
    private static final double[] RED = { 36, 4, 44, 12 };
    private static final double[] WHITE = { 100, 4, 108, 12 };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityBarrier b = (TileEntityBarrier) te;
        int lit = -1;
        if (b.isWarning()) {
            lit = (int) (b.getWorldObj().getTotalWorldTime() / 10L % 2L);
        }
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-b.angle, 0.0F, 1.0F, 0.0F);
        boolean lamps = !(b instanceof TileEntityBarrierLeft);
        draw(b.getProgress(partialTicks), b.side, lamps);
        if (lamps) drawLenses(lit);
        GL11.glPopMatrix();
    }

    static void draw(double progress, int side, boolean lamps) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // foundation plate, pedestal and motor drive cabinet
        box(t, -0.32D, 0.32D, 0, 0.08D, -0.3D, lamps ? MAST_Z + 0.12D : 0.3D, DARK);
        box(t, -0.18D, 0.18D, 0.08D, 1.02D, -0.14D, 0.14D, METAL);
        box(t, -0.24D, 0.24D, 1.02D, 1.12D, -0.2D, 0.2D, METAL);
        box(t, -0.26D, 0.26D, 1.12D, 1.56D, -0.27D, 0.27D, METAL);
        box(t, -0.29D, 0.29D, 1.56D, 1.62D, -0.29D, 0.29D, DARK);
        bar(t, -side * 0.26D, 1.25D, -side * 0.42D, 1.25D, 0.2D, -0.14D, 0.14D, DARK);
        disc(t, 0, PIVOT_Y, 0.08D, -0.39D, 0.39D, DARK);

        if (lamps) {
            // lamp mast with two lamps
            box(t, -0.05D, 0.05D, 0.08D, 2.5D, MAST_Z - 0.05D, MAST_Z + 0.05D, METAL);
            for (int i = -1; i <= 1; i += 2) {
                bar(t, 0, 2.22D, i * 0.48D, 2.28D, 0.05D, MAST_Z - 0.025D, MAST_Z + 0.025D, METAL);
                bar(t, i * 0.47D, 2.27D, i * LAMP_X, 2.6D, 0.05D, MAST_Z - 0.025D, MAST_Z + 0.025D, METAL);
                disc(t, i * LAMP_X, LAMP_Y, 0.34D, MAST_Z - 0.1D, MAST_Z + 0.1D, DARK);
                hood(t, i * LAMP_X, LAMP_Y, 0.27D, MAST_Z + 0.1D);
            }
            box(t, -0.08D, 0.08D, 2.3D, 2.46D, MAST_Z, MAST_Z + 0.12D, DARK);

            // the "A" plate
            double front = MAST_Z + 0.07D;
            box(t, -0.12D, 0.12D, 1.74D, 2.12D, MAST_Z + 0.05D, front, WHITE);
            bar(t, -0.07D, 1.78D, -0.008D, 2.08D, 0.035D, front, front + 0.01D, DARK);
            bar(t, 0.07D, 1.78D, 0.008D, 2.08D, 0.035D, front, front + 0.01D, DARK);
            bar(t, -0.045D, 1.89D, 0.045D, 1.89D, 0.03D, front, front + 0.01D, DARK);
        }

        // everything below turns around the pivot
        double up = Math.toRadians((1.0D - progress) * RAISED_DEGREES);
        double c = Math.cos(up), s = Math.sin(up);

        // forked arm on both sides of the cabinet, with a red weight at each end
        for (int i = -1; i <= 1; i += 2) {
            double near = Math.min(i * 0.29D, i * 0.37D), far = Math.max(i * 0.29D, i * 0.37D);
            turned(t, c, s, side, -0.3D, 0, 0.62D, 0, 0.13D, near, far, METAL);
            turned(t, c, s, side, -0.3D, 0, -1.05D, -0.16D, 0.11D, near, far, METAL);
            double[] w = spin(c, s, side, -1.05D, -0.16D);
            disc(t, w[0], w[1], 0.24D, Math.min(i * 0.37D, i * 0.48D), Math.max(i * 0.37D, i * 0.48D), RED);
            disc(t, w[0], w[1], 0.06D, Math.min(i * 0.48D, i * 0.5D), Math.max(i * 0.48D, i * 0.5D), METAL);
        }
        // cross tie, boom holder and the thin striped boom
        turned(t, c, s, side, 0.5D, 0, 0.64D, 0, 0.11D, -0.37D, 0.37D, METAL);
        turned(t, c, s, side, 0.6D, 0, 1.3D, 0, 0.18D, -0.07D, 0.07D, METAL);
        turned(t, c, s, side, 1.2D, 0, BOOM_LENGTH, 0, 0.13D, -0.04D, 0.04D, STRIPES);

        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** The red lenses; the lit one ignores world light so that it glows at night. */
    private static void drawLenses(int lit) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        for (int i = 0; i < 2; i++) {
            boolean on = i == lit;
            if (on) {
                GL11.glDisable(GL11.GL_LIGHTING);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            }
            t.startDrawingQuads();
            disc(t, (i * 2 - 1) * LAMP_X, LAMP_Y, 0.21D, MAST_Z + 0.1D, MAST_Z + 0.12D, on ? LENS_ON : LENS_OFF);
            t.draw();
            if (on) {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
                GL11.glEnable(GL11.GL_LIGHTING);
            }
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** A straight bar in the XY plane, z0..z1 deep. */
    private static void bar(Tessellator t, double x1, double y1, double x2, double y2,
                            double th, double z0, double z1, double[] uv) {
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        double nx = -dy / len * th * 0.5D, ny = dx / len * th * 0.5D;
        prism(t, new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny },
            { x1 - nx, y1 - ny } }, z0, z1, uv);
    }

    /** A visor over the upper part of a lens, longest at the top. */
    private static void hood(Tessellator t, double cx, double cy, double r, double z) {
        int parts = DISC_SIDES / 2 + 2;
        double start = -Math.PI / DISC_SIDES * 2.0D, step = Math.PI * 2.0D / DISC_SIDES;
        for (int i = 0; i < parts; i++) {
            double a0 = start + step * i, a1 = a0 + step;
            double[] p = { cx + Math.cos(a0) * r, cy + Math.sin(a0) * r };
            double[] q = { cx + Math.cos(a1) * r, cy + Math.sin(a1) * r };
            double z0 = z + 0.1D + 0.26D * Math.max(0.0D, Math.sin(a0));
            double z1 = z + 0.1D + 0.26D * Math.max(0.0D, Math.sin(a1));
            face(t, p, z, q, z, q, z1, p, z0, DARK, Math.cos(a0), Math.sin(a0), 0);
        }
    }

    private static void box(Tessellator t, double x0, double x1, double y0, double y1,
                            double z0, double z1, double[] uv) {
        prism(t, new double[][] { { x0, y1 }, { x1, y1 }, { x1, y0 }, { x0, y0 } }, z0, z1, uv);
    }

    /** A point of the moving arm: blocks along the boom from the pivot and across it. */
    private static double[] spin(double c, double s, int side, double along, double across) {
        return new double[] { side * (along * c - across * s), PIVOT_Y + along * s + across * c };
    }

    /** A bar of the moving arm between two points given as for spin(). */
    private static void turned(Tessellator t, double c, double s, int side, double a1, double b1,
                               double a2, double b2, double th, double z0, double z1, double[] uv) {
        double[] p = spin(c, s, side, a1, b1), q = spin(c, s, side, a2, b2);
        bar(t, p[0], p[1], q[0], q[1], th, z0, z1, uv);
    }

    /** A round disc facing Z; the texture area is projected flat onto it. */
    private static void disc(Tessellator t, double cx, double cy, double r, double z0, double z1, double[] uv) {
        double u = (uv[0] + uv[2]) * 0.5D / ATLAS, v = (uv[1] + uv[3]) * 0.5D / ATLAS;
        double du = (uv[2] - uv[0]) * 0.5D / ATLAS, dv = (uv[3] - uv[1]) * 0.5D / ATLAS;
        double step = Math.PI * 2.0D / DISC_SIDES;
        for (int i = 0; i < DISC_SIDES; i++) {
            double c0 = Math.cos(step * i), s0 = Math.sin(step * i);
            double c1 = Math.cos(step * (i + 1)), s1 = Math.sin(step * (i + 1));
            double x0 = cx + c0 * r, y0 = cy + s0 * r, x1 = cx + c1 * r, y1 = cy + s1 * r;

            // front and back: one slice each, as a quad with a doubled last corner
            for (int k = 0; k < 2; k++) {
                double z = k == 0 ? z0 : z1;
                t.setNormal(0.0F, 0.0F, k == 0 ? -1.0F : 1.0F);
                t.addVertexWithUV(cx, cy, z, u, v);
                t.addVertexWithUV(x0, y0, z, u + c0 * du, v - s0 * dv);
                t.addVertexWithUV(x1, y1, z, u + c1 * du, v - s1 * dv);
                t.addVertexWithUV(x1, y1, z, u + c1 * du, v - s1 * dv);
            }

            // rim
            double mid = step * (i + 0.5D);
            face(t, new double[] { x0, y0 }, z0, new double[] { x1, y1 }, z0, new double[] { x1, y1 }, z1,
                new double[] { x0, y0 }, z1, uv, Math.cos(mid), Math.sin(mid), 0);
        }
    }

    /** Extrudes a four-point outline: points 0-1 run along the top edge of the texture. */
    private static void prism(Tessellator t, double[][] p, double z0, double z1, double[] uv) {
        face(t, p[0], z1, p[1], z1, p[2], z1, p[3], z1, uv, 0, 0, 1);
        face(t, p[0], z0, p[1], z0, p[2], z0, p[3], z0, uv, 0, 0, -1);
        face(t, p[0], z0, p[1], z0, p[1], z1, p[0], z1, uv, 0, 1, 0);
        face(t, p[3], z0, p[2], z0, p[2], z1, p[3], z1, uv, 0, -1, 0);
        face(t, p[0], z0, p[0], z1, p[3], z1, p[3], z0, uv, -1, 0, 0);
        face(t, p[1], z0, p[1], z1, p[2], z1, p[2], z0, uv, 1, 0, 0);
    }

    private static void face(Tessellator t, double[] a, double az, double[] b, double bz, double[] c, double cz,
                             double[] d, double dz, double[] uv, double nx, double ny, double nz) {
        double u0 = uv[0] / ATLAS, v0 = uv[1] / ATLAS, u1 = uv[2] / ATLAS, v1 = uv[3] / ATLAS;
        t.setNormal((float) nx, (float) ny, (float) nz);
        t.addVertexWithUV(a[0], a[1], az, u0, v0);
        t.addVertexWithUV(b[0], b[1], bz, u1, v0);
        t.addVertexWithUV(c[0], c[1], cz, u1, v1);
        t.addVertexWithUV(d[0], d[1], dz, u0, v1);
    }
}
