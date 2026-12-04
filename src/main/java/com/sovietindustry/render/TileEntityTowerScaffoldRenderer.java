package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTowerScaffold;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Малює скафолд під баштовим краном. */
@SideOnly(Side.CLIENT)
public class TileEntityTowerScaffoldRenderer extends TileEntitySpecialRenderer {

    private final ModelTowerScaffold model = new ModelTowerScaffold();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        RenderHelper.enableStandardItemLighting();
        int color = tile instanceof TileEntityTowerScaffold ? ((TileEntityTowerScaffold) tile).color
                : TileEntityTowerScaffold.DEFAULT_COLOR;
        model.render(color);
        GL11.glPopMatrix();
    }
}
