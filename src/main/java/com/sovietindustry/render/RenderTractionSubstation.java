package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTractionSubstation;
import com.sovietindustry.tileentities.TileEntityTractionSubstation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Renderer of the traction substation; the wires are drawn by its ports. */
@SideOnly(Side.CLIENT)
public class RenderTractionSubstation extends TileEntitySpecialRenderer {
    private final ModelTractionSubstation model = new ModelTractionSubstation();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityTractionSubstation sub = (TileEntityTractionSubstation) te;
        if (!sub.isSynced()) return;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-sub.angle, 0.0F, 1.0F, 0.0F);
        // the footprint is 14 wide, so its centre is half a block from the master
        GL11.glTranslated(-0.5D, 0.0D, 0.0D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        model.renderAll();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }
}
