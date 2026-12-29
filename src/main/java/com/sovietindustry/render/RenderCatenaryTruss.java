package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.blocks.BlockCatenaryTruss;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/** Builds the girder block from square steel profiles. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryTruss implements ISimpleBlockRenderingHandler {
    private static final double CHORD = 0.06D;
    private static final double BRACE = 0.038D;
    /** Height and width of the girder; it sits on the bottom of its block. */
    public static final double HEIGHT = 0.9D;
    public static final double WIDTH = 0.9D;

    private final int id;

    public RenderCatenaryTruss(int id) {
        this.id = id;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
                                    RenderBlocks renderer) {
        Tessellator t = Tessellator.instance;
        t.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        int meta = world.getBlockMetadata(x, y, z);
        build(t, (BlockCatenaryTruss) block, x, y, z, (meta & 1) != 0, (meta & 2) != 0, false);
        brackets(t, block.getIcon(0, 0), world, x, y, z, (meta & 1) != 0);
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks renderer) {
        Tessellator t = Tessellator.instance;
        GL11.glPushMatrix();
        GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
        t.startDrawingQuads();
        build(t, (BlockCatenaryTruss) block, -0.5D, -HEIGHT / 2.0D, -0.5D, false, true, true);
        t.draw();
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }

    private static void build(Tessellator t, BlockCatenaryTruss block, double x, double y, double z,
                              boolean alongZ, boolean descends, boolean item) {
        IIcon icon = block.getIcon(0, 0);
        double[] o = { x, y, z };
        double lo = CHORD / 2.0D, top = HEIGHT - lo, a = BRACE / 2.0D, b = 1.0D - a;
        double near = 0.5D - WIDTH / 2.0D + lo, far = 0.5D + WIDTH / 2.0D - lo;
        // points are given as: along the girder, up, across
        for (double up : new double[] { lo, top }) {
            for (double side : new double[] { near, far }) {
                bar(t, icon, o, alongZ, item, 0, up, side, 1, up, side, CHORD);
            }
        }
        double from = descends ? top : lo, to = descends ? lo : top;
        for (double side : new double[] { near, far }) {
            bar(t, icon, o, alongZ, item, a, lo, side, a, top, side, BRACE);
            bar(t, icon, o, alongZ, item, b, lo, side, b, top, side, BRACE);
            bar(t, icon, o, alongZ, item, a, from, side, b, to, side, BRACE);
            if (block.middle) bar(t, icon, o, alongZ, item, a, to, side, b, from, side, BRACE);
        }
        // top and bottom lacing
        for (double up : new double[] { lo, top }) {
            bar(t, icon, o, alongZ, item, a, up, near, a, up, far, BRACE);
            bar(t, icon, o, alongZ, item, b, up, near, b, up, far, BRACE);
            bar(t, icon, o, alongZ, item, a, up, near, b, up, far, BRACE);
        }
    }

    /** Steel brackets where the girder rests on a concrete pole or ends beside it. */
    private static void brackets(Tessellator t, IIcon icon, IBlockAccess world, int x, int y, int z,
                                 boolean alongZ) {
        double[] o = { x, y, z };
        double half = RenderCatenaryPole.HALF, lo = CHORD / 2.0D;
        double near = 0.5D - WIDTH / 2.0D + lo, far = 0.5D + WIDTH / 2.0D - lo;
        double c0 = 0.5D - half, c1 = 0.5D + half;

        if (RenderCatenaryArm.isPole(world, x, y - 1, z)) {
            // the girder sits on top of the pole: cross plates with a strut to each side
            for (double s : new double[] { c0, c1 }) {
                bar(t, icon, o, alongZ, false, s, -lo, near, s, -lo, far, CHORD);
                bar(t, icon, o, alongZ, false, s, -0.55D, c0, s, -lo, near, CHORD);
                bar(t, icon, o, alongZ, false, s, -0.55D, c1, s, -lo, far, CHORD);
            }
            band(t, icon, o, alongZ, 0.5D, -0.1D);
            band(t, icon, o, alongZ, 0.5D, -0.55D);
        }

        for (int dir = -1; dir <= 1; dir += 2) {
            int px = alongZ ? x : x + dir, pz = alongZ ? z + dir : z;
            if (!RenderCatenaryArm.isPole(world, px, y, pz)) continue;
            // the girder ends beside the pole: a console reaching from the pole face under the girder
            double face = dir < 0 ? -0.5D + half : 1.5D - half;
            double end = face - dir * 0.65D;
            for (double[] c : new double[][] { { c0, near }, { c1, far } }) {
                bar(t, icon, o, alongZ, false, face, -lo, c[0], end, -lo, c[1], CHORD);
                bar(t, icon, o, alongZ, false, face, -0.6D, c[0], end, -lo, c[1], CHORD);
            }
            bar(t, icon, o, alongZ, false, end, -lo, near, end, -lo, far, CHORD);
            band(t, icon, o, alongZ, 0.5D + dir, -lo);
            band(t, icon, o, alongZ, 0.5D + dir, -0.6D);
        }
    }

    /** A steel band around the square pole whose centre is at the given position along the girder. */
    private static void band(Tessellator t, IIcon icon, double[] o, boolean alongZ, double s, double up) {
        double h = RenderCatenaryPole.HALF + 0.015D;
        bar(t, icon, o, alongZ, false, s - h, up, 0.5D - h, s + h, up, 0.5D - h, 0.05D);
        bar(t, icon, o, alongZ, false, s - h, up, 0.5D + h, s + h, up, 0.5D + h, 0.05D);
        bar(t, icon, o, alongZ, false, s - h, up, 0.5D - h, s - h, up, 0.5D + h, 0.05D);
        bar(t, icon, o, alongZ, false, s + h, up, 0.5D - h, s + h, up, 0.5D + h, 0.05D);
    }

    private static void bar(Tessellator t, IIcon icon, double[] o, boolean alongZ, boolean item,
                            double s0, double y0, double c0, double s1, double y1, double c1, double th) {
        double[] p = alongZ ? new double[] { c0, y0, s0 } : new double[] { s0, y0, c0 };
        double[] q = alongZ ? new double[] { c1, y1, s1 } : new double[] { s1, y1, c1 };
        double[] d = unit(q[0] - p[0], q[1] - p[1], q[2] - p[2]);
        double[] ref = Math.abs(d[1]) > 0.9D ? new double[] { 1, 0, 0 } : new double[] { 0, 1, 0 };
        double[] u = cross(d, ref);
        u = unit(u[0], u[1], u[2]);
        double[] v = cross(d, u);
        double h = th / 2.0D;
        double len = Math.sqrt((q[0] - p[0]) * (q[0] - p[0]) + (q[1] - p[1]) * (q[1] - p[1]) + (q[2] - p[2]) * (q[2] - p[2]));
        double[][] c = new double[8][3];
        for (int i = 0; i < 3; i++) {
            double base0 = o[i] + p[i], base1 = o[i] + q[i];
            double[] off = { (u[i] + v[i]) * h, (-u[i] + v[i]) * h, (-u[i] - v[i]) * h, (u[i] - v[i]) * h };
            for (int k = 0; k < 4; k++) {
                c[k][i] = base0 + off[k];
                c[k + 4][i] = base1 + off[k];
            }
        }
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) % 4;
            double[] normal = unit(c[k][0] + c[n][0] - 2 * (o[0] + p[0]), c[k][1] + c[n][1] - 2 * (o[1] + p[1]),
                c[k][2] + c[n][2] - 2 * (o[2] + p[2]));
            quad(t, icon, item, normal, th, len, c[k], c[n], c[n + 4], c[k + 4]);
        }
        quad(t, icon, item, new double[] { -d[0], -d[1], -d[2] }, th, th, c[0], c[1], c[2], c[3]);
        quad(t, icon, item, d, th, th, c[4], c[5], c[6], c[7]);
    }

    /** Emits the face counter-clockwise as seen from the side its normal points to. */
    private static void quad(Tessellator t, IIcon icon, boolean item, double[] n,
                             double across, double along, double[]... p) {
        double[] e1 = { p[1][0] - p[0][0], p[1][1] - p[0][1], p[1][2] - p[0][2] };
        double[] e2 = { p[2][0] - p[0][0], p[2][1] - p[0][1], p[2][2] - p[0][2] };
        double[] f = cross(e1, e2);
        boolean flip = f[0] * n[0] + f[1] * n[1] + f[2] * n[2] < 0;
        if (item) {
            t.setNormal((float) n[0], (float) n[1], (float) n[2]);
        } else {
            float shade = (float) (0.6D * Math.abs(n[0]) + 0.8D * Math.abs(n[2]) + (n[1] > 0 ? n[1] : -0.5D * n[1]));
            shade = Math.min(1.0F, Math.max(0.5F, shade));
            t.setColorOpaque_F(shade, shade, shade);
        }
        double du = 16.0D * Math.min(1.0D, across), dv = 16.0D * Math.min(1.0D, along);
        double[][] uv = { { 0, 0 }, { du, 0 }, { du, dv }, { 0, dv } };
        for (int i = 0; i < 4; i++) {
            int k = flip ? 3 - i : i;
            t.addVertexWithUV(p[k][0], p[k][1], p[k][2], icon.getInterpolatedU(uv[k][0]), icon.getInterpolatedV(uv[k][1]));
        }
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] };
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[] { x / l, y / l, z / l };
    }
}
