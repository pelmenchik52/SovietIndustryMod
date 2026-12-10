package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTowerBase;
import com.sovietindustry.tileentities.TileEntityTowerBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Renderer of the tower crane base. */
@SideOnly(Side.CLIENT)
public class TileEntityTowerBaseRenderer extends TileEntitySpecialRenderer {
    private final ModelTowerBase model = new ModelTowerBase();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float pt) {
        if (!(tile instanceof TileEntityTowerBase)) return;
        TileEntityTowerBase te = (TileEntityTowerBase) tile;
        if (!te.isMaster()) return;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-90.0F * te.facing, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        model.render(te.color);
        GL11.glPopMatrix();
    }
}
