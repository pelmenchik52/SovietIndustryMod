package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTowerCrane;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

@SideOnly(Side.CLIENT)
public class TileEntityTowerCraneRenderer extends TileEntitySpecialRenderer {

    private final ModelTowerCrane model = new ModelTowerCrane();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float pt) {
        TileEntityTowerCrane te = (TileEntityTowerCrane) tile;
        double phi = te.prevPhi + (te.phi - te.prevPhi) * pt;
        double trol = te.prevTrol + (te.trol - te.prevTrol) * pt;
        double rope = te.prevRope + (te.rope - te.prevRope) * pt;
        int c = te.color;
        float r = ((c >> 16) & 255) / 255.0F;
        float g = ((c >> 8) & 255) / 255.0F;
        float b = (c & 255) / 255.0F;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        RenderHelper.enableStandardItemLighting();
        model.render(phi, trol, rope, r, g, b);
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
    }
}
