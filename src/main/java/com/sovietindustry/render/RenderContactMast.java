package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.CatenaryAim;
import com.sovietindustry.tileentities.TileEntityContactMast;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Draws the contact mast; all parts follow the mast and wire heights. */
@SideOnly(Side.CLIENT)
public class RenderContactMast extends TileEntitySpecialRenderer {
    static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/contact_mast.png");
    // own 512x512 texture: one 16 px column per material, 16 px along a part is one block
    static final double[] CONCRETE = { 0.0D, 0.0D, 16.0D, 8.0D };
    static final double[] DARK = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityContactMast m = (TileEntityContactMast) te;
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-m.angle, 0.0F, 1.0F, 0.0F);
        draw(m.mastHeight, m.wireHeight, m.wireOffset);
        AimOutline.draw(CatenaryAim.armBox(m.wireHeight, m.wireOffset), 0.0D);
        GL11.glPopMatrix();

        LepWireRenderer.render(m, x, y, z);
    }

    static void draw(double h, double w, double off) {
        draw(h, w, off, true);
    }

    static void draw(double h, double w, double off, boolean feederArm) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        List<Object> key = DisplayLists.key("mast", h, w, off, feederArm);
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            build(h, w, off, feederArm);
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void build(double h, double w, double off, boolean feederArm) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        // foundation, slightly tapered concrete pole, collars at the joint and the top
        LepGeo.boxUV(t, 0, 0.15D, 0, 0.3D, 0.15D, 0.3D, DARK, ATLAS);
        double joint = w - 0.3D;
        beam(t, 0, 0, 0, joint, 0.34D, CONCRETE, 0.0D);
        beam(t, 0, joint, 0, h, 0.29D, CONCRETE, joint);
        collar(t, joint - 0.09D, 0.21D);
        collar(t, joint + 0.09D, 0.2D);
        collar(t, h - 0.27D, 0.2D);
        collar(t, h - 0.04D, 0.22D);

        // inclined strut from the joint up to the tip above the wire
        double tipY = h + 0.35D;
        line(t, -0.12D, joint, -off, tipY, 0.11D, DARK);

        // top tie with its insulator next to the pole
        double tieY = h - 0.15D;
        double ex = -off + 0.12D, ey = tipY - 0.09D;
        double mx = -0.75D, my = tieY + (ey - tieY) * (mx + 0.14D) / (ex + 0.14D);
        line(t, -0.14D, tieY, mx, my, 0.05D, DARK);
        line(t, mx, my, ex, ey, 0.06D, DARK);
        insulator(t, -0.14D, tieY, mx, my);

        // bracket under the tip and the hanging insulator holding the messenger
        double msg = TileEntityContactMast.messengerHeight(h, w);
        double top = tipY - 0.3D;
        line(t, -off + 0.16D, tipY - 0.05D, -off, top, 0.07D, DARK);
        line(t, -off, tipY, -off, top, 0.09D, DARK);
        double low = Math.min(top, msg + 0.7D);
        line(t, -off, top, -off, low, 0.03D, DARK);
        insulator(t, -off, low, -off, msg);

        // horizontal arm running from the strut out past the wire
        double armY = w + 0.4D;
        double root = -0.12D + (-off + 0.12D) * (armY - joint) / (tipY - joint);
        double armEnd = -(off + 1.35D);
        line(t, root, armY, armEnd, armY, 0.1D, DARK);

        // registration hook: drops from the arm and reaches back to the contact wire
        double dropX = -(off + 1.1D);
        line(t, dropX, armY, dropX, w + 0.14D, 0.06D, DARK);
        line(t, dropX, w + 0.14D, dropX + 0.4D, w + 0.12D, 0.06D, DARK);
        line(t, dropX + 0.4D, w + 0.12D, -off, w, 0.05D, DARK);

        if (!feederArm) {
            t.draw();
            return;
        }
        // separate crossarm for the feeder behind the pole, with its brace and hanging insulator
        double fx = TileEntityContactMast.FEEDER_X;
        double fy = h - 0.1D;
        line(t, 0.1D, fy, fx + 0.06D, fy, 0.08D, DARK);
        line(t, 0.12D, fy - 0.6D, fx * 0.55D, fy, 0.05D, DARK);
        line(t, fx, fy, fx, fy - 0.15D, 0.04D, DARK);
        insulator(t, fx, fy - 0.15D, fx, h - 0.95D);

        t.draw();
    }

    static void collar(Tessellator t, double y, double half) {
        LepGeo.boxUV(t, 0, y, 0, half, 0.045D, half, CONCRETE, ATLAS);
    }

    static void line(Tessellator t, double x1, double y1, double x2, double y2, double th, double[] uv) {
        beam(t, x1, y1, x2, y2, th, uv, 0.0D);
    }

    /**
     * Square beam in the XY plane with one quad per side, so the texture runs once along it and
     * never restarts. from is the distance along the texture at which the beam begins.
     */
    static void beam(Tessellator t, double x1, double y1, double x2, double y2,
                             double th, double[] uv, double from) {
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-6D) return;
        double h = th * 0.5D;
        double nx = -dy / len * h, ny = dx / len * h;
        // cross-section corners: x, y, z
        double[][] c = { { nx, ny, h }, { -nx, -ny, h }, { -nx, -ny, -h }, { nx, ny, -h } };
        double u0 = (uv[0] + 0.05D) / ATLAS, u1 = (uv[2] - 0.05D) / ATLAS;
        double v0 = from * 16.0D / ATLAS, v1 = Math.min(1.0D, (from + len) * 16.0D / ATLAS);
        for (int k = 0; k < 4; k++) {
            double[] a = c[k], b = c[(k + 1) & 3];
            double mx = a[0] + b[0], my = a[1] + b[1], mz = a[2] + b[2];
            double ml = Math.sqrt(mx * mx + my * my + mz * mz);
            t.setNormal((float) (mx / ml), (float) (my / ml), (float) (mz / ml));
            t.addVertexWithUV(x1 + a[0], y1 + a[1], a[2], u0, v0);
            t.addVertexWithUV(x1 + b[0], y1 + b[1], b[2], u1, v0);
            t.addVertexWithUV(x2 + b[0], y2 + b[1], b[2], u1, v1);
            t.addVertexWithUV(x2 + a[0], y2 + a[1], a[2], u0, v1);
        }
        double vEnd = th * 16.0D / ATLAS;
        t.setNormal((float) (dx / len), (float) (dy / len), 0.0F);
        for (int k = 0; k < 4; k++) {
            t.addVertexWithUV(x2 + c[k][0], y2 + c[k][1], c[k][2], k == 0 || k == 3 ? u1 : u0, k < 2 ? vEnd : 0);
        }
        t.setNormal((float) (-dx / len), (float) (-dy / len), 0.0F);
        for (int k = 3; k >= 0; k--) {
            t.addVertexWithUV(x1 + c[k][0], y1 + c[k][1], c[k][2], k == 0 || k == 3 ? u1 : u0, k < 2 ? vEnd : 0);
        }
    }

    /** Ribbed porcelain body over the middle of the given segment. */
    static void insulator(Tessellator t, double x1, double y1, double x2, double y2) {
        line(t, x1, y1, x2, y2, 0.05D, DARK);
        for (int i = 0; i < 4; i++) {
            double a = 0.14D + i * 0.19D, b = a + 0.13D;
            line(t, x1 + (x2 - x1) * a, y1 + (y2 - y1) * a, x1 + (x2 - x1) * b, y1 + (y2 - y1) * b, 0.19D, PORCELAIN);
        }
    }
}
