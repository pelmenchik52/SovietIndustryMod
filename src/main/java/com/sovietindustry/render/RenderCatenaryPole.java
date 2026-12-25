package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.blocks.BlockCatenaryPole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Square concrete pole of a rigid crossbeam. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryPole extends TileEntitySpecialRenderer {
    private static final double[] CONCRETE = { 0.0D, 0.0D, 16.0D, 8.0D };
    private static final double[] DARK = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        draw();
        GL11.glPopMatrix();
    }

    /** Same square concrete pole as the contact mast: two sections and collars. */
    static void draw() {
        double h = BlockCatenaryPole.HEIGHT;
        double joint = 6.2D;
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        LepGeo.boxUV(t, 0, 0.15D, 0, 0.3D, 0.15D, 0.3D, DARK, ATLAS);
        RenderContactMast.beam(t, 0, 0, 0, joint, 0.34D, CONCRETE, 0.0D);
        RenderContactMast.beam(t, 0, joint, 0, h, 0.29D, CONCRETE, joint);
        RenderContactMast.collar(t, joint - 0.09D, 0.21D);
        RenderContactMast.collar(t, joint + 0.09D, 0.2D);
        RenderContactMast.collar(t, h - 0.27D, 0.2D);
        RenderContactMast.collar(t, h - 0.05D, 0.22D);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
