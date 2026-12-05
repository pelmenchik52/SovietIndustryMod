package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTowerScaffold;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Малює скафолд під баштовим краном з центральної клітинки, повернутий за напрямком (драбина на правій стінці). */
@SideOnly(Side.CLIENT)
public class TileEntityTowerScaffoldRenderer extends TileEntitySpecialRenderer {

    private final ModelTowerScaffold model = new ModelTowerScaffold();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float pt) {
        if (!(tile instanceof TileEntityTowerScaffold)) return;
        TileEntityTowerScaffold te = (TileEntityTowerScaffold) tile;
        if (!te.isMaster()) return;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-90.0F * te.facing, 0.0F, 1.0F, 0.0F); // 0 = +Z, 1 = -X, 2 = -Z, 3 = +X
        RenderHelper.enableStandardItemLighting();
        model.render(te.color);
        GL11.glPopMatrix();
    }
}
