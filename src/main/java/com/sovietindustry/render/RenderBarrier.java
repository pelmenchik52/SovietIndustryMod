package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityBarrier;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Draws the crossing barrier: stand, two lamps and a 6 block boom with its counterweight. */
@SideOnly(Side.CLIENT)
public class RenderBarrier extends TileEntitySpecialRenderer {
    static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/barrier.png");

    private static final double PIVOT_Y = 1.3D;
    private static final double BOOM_LENGTH = 6.0D;
    private static final double RAISED_DEGREES = 85.0D;
    private static final double LAMP_X = 0.6D;
    private static final double LAMP_Y = 2.75D;
    private static final double ATLAS = 512.0D;

    // texture areas: u0, v0, u1, v1
    private static final double[] STRIPES = { 0, 0, 510, 16 };
    private static final double[] METAL = { 1, 33, 31, 63 };
    private static final double[] DARK = { 33, 33, 63, 63 };
    private static final double[] LENS_OFF = { 65, 33, 95, 63 };
    private static final double[] LENS_ON = { 97, 33, 127, 63 };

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
        draw(b.getProgress(partialTicks), b.side);
        drawLenses(lit);
        GL11.glPopMatrix();
    }

    static void draw(double progress, int side) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // stand: four legs, lower and upper frame, turntable
        for (int i = -1; i <= 1; i += 2) {
            bar(t, i * 0.24D, 0, i * 0.24D, 0.82D, 0.08D, -0.24D, -0.16D, METAL);
            bar(t, i * 0.24D, 0, i * 0.24D, 0.82D, 0.08D, 0.16D, 0.24D, METAL);
            bar(t, i * 0.24D, 0.16D, i * 0.24D, 0.24D, 0.08D, -0.16D, 0.16D, METAL);
        }
        bar(t, -0.24D, 0.2D, 0.24D, 0.2D, 0.08D, -0.24D, -0.16D, METAL);
        bar(t, -0.24D, 0.2D, 0.24D, 0.2D, 0.08D, 0.16D, 0.24D, METAL);
        bar(t, -0.34D, 0.86D, 0.34D, 0.86D, 0.08D, -0.3D, 0.3D, METAL);
        bar(t, 0, 0.9D, 0, 1.08D, 0.36D, -0.18D, 0.18D, DARK);
        bar(t, -0.24D, 1.12D, 0.24D, 1.12D, 0.08D, -0.22D, 0.16D, METAL);

        // lamp post and its two arms
        bar(t, 0, 1.12D, 0, 2.3D, 0.1D, -0.05D, 0.05D, METAL);
        for (int i = -1; i <= 1; i += 2) {
            bar(t, 0, 2.02D, i * 0.42D, 2.1D, 0.06D, -0.03D, 0.03D, METAL);
            bar(t, i * 0.42D, 2.1D, i * LAMP_X, 2.45D, 0.06D, -0.03D, 0.03D, METAL);
            disc(t, i * LAMP_X, LAMP_Y, 0.34D, -0.14D, 0.14D, DARK);
        }

        // boom, holder and counterweight turn around the pivot
        double up = Math.toRadians((1.0D - progress) * RAISED_DEGREES);
        double c = Math.cos(up), s = Math.sin(up);
        turned(t, c, s, side, -0.35D, 0.9D, 0.2D, 0.2D, 0.32D, METAL);
        turned(t, c, s, side, 0.9D, BOOM_LENGTH, 0.13D, 0.22D, 0.3D, STRIPES);
        turned(t, c, s, side, -1.0D, -0.3D, 0.26D, 0.18D, 0.34D, METAL);
        turned(t, c, s, side, -1.2D, -0.95D, 0.4D, 0.16D, 0.36D, DARK);
        turned(t, c, s, side, -0.08D, 0.08D, 0.12D, 0.32D, 0.36D, DARK);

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
            disc(t, (i * 2 - 1) * LAMP_X, LAMP_Y, 0.21D, 0.14D, 0.16D, on ? LENS_ON : LENS_OFF);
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

    /** Part of the moving arm, from..to blocks from the pivot along the boom. */
    private static void turned(Tessellator t, double c, double s, int side, double from, double to,
                               double th, double z0, double z1, double[] uv) {
        double h = th * 0.5D;
        double[][] p = { { from, h }, { to, h }, { to, -h }, { from, -h } };
        for (int i = 0; i < 4; i++) {
            double along = p[i][0], across = p[i][1];
            p[i] = new double[] { side * (along * c - across * s), PIVOT_Y + along * s + across * c };
        }
        prism(t, p, z0, z1, uv);
    }

    private static void disc(Tessellator t, double cx, double cy, double r, double z0, double z1, double[] uv) {
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4.0D * i + Math.PI / 8.0D;
            p[i] = new double[] { cx + Math.cos(a) * r, cy + Math.sin(a) * r };
        }
        // an octagon as three quads, front and back, then the rim
        int[][] faces = { { 0, 1, 2, 3 }, { 0, 3, 4, 7 }, { 7, 4, 5, 6 } };
        for (int[] f : faces) {
            face(t, p[f[0]], z1, p[f[1]], z1, p[f[2]], z1, p[f[3]], z1, uv, 0, 0, 1);
            face(t, p[f[3]], z0, p[f[2]], z0, p[f[1]], z0, p[f[0]], z0, uv, 0, 0, -1);
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4.0D * (i + 1);
            double[] q = p[(i + 1) % 8];
            face(t, p[i], z0, q, z0, q, z1, p[i], z1, uv, Math.cos(a), Math.sin(a), 0);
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
