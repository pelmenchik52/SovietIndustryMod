package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityCatenaryArm;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Post, horizontal arm with a stay above it, and a hanging insulator at the tip. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryArm extends TileEntitySpecialRenderer {
    private static final double[] DARK = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityCatenaryArm arm = (TileEntityCatenaryArm) te;
        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-arm.angle, 0.0F, 1.0F, 0.0F);
        draw();
        GL11.glPopMatrix();

        LepWireRenderer.render(arm, x, y, z);
    }

    static void draw() {
        double tip = TileEntityCatenaryArm.TIP_X;
        double low = TileEntityCatenaryArm.FEEDER_Y;
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        line(t, 0, 0, 0, 1.8D, 0.12D);
        line(t, 0, 0.95D, tip - 0.1D, 0.95D, 0.09D);
        line(t, 0, 1.75D, tip + 0.1D, 0.97D, 0.05D);
        line(t, 0, 0.35D, -0.7D, 0.95D, 0.05D);
        line(t, tip, 0.95D, tip, low, 0.04D);
        for (int i = 0; i < 3; i++) {
            LepGeo.boxUV(t, tip, low + 0.1D + i * 0.13D, 0, 0.11D, 0.04D, 0.11D, PORCELAIN, ATLAS);
        }
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void line(Tessellator t, double x1, double y1, double x2, double y2, double th) {
        RenderContactMast.beam(t, x1, y1, x2, y2, th, DARK, 0.0D);
    }
}
