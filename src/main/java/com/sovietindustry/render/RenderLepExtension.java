package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.blocks.BlockLepExtension;
import com.sovietindustry.models.ModelLepExtension;
import com.sovietindustry.tileentities.TileEntityLepExtension;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Renderer of the pylon extension section. */
@SideOnly(Side.CLIENT)
public class RenderLepExtension extends TileEntitySpecialRenderer {
    private final ModelLepExtension model = new ModelLepExtension();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        Block block = te.getBlockType();
        if (!(block instanceof BlockLepExtension)) return;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-((TileEntityLepExtension) te).angle, 0.0F, 1.0F, 0.0F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        model.render(((BlockLepExtension) block).type);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }
}
