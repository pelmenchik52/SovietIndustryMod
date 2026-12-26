package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelFeederPole;
import com.sovietindustry.tileentities.TileEntityFeederPole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

@SideOnly(Side.CLIENT)
public class RenderFeederPole extends TileEntitySpecialRenderer {
    private final ModelFeederPole model = new ModelFeederPole();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityFeederPole pole = (TileEntityFeederPole) te;
        if (pole.isSynced()) {
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef(-pole.angle, 0.0F, 1.0F, 0.0F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            model.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }
        LepWireRenderer.render(pole, x, y, z);
    }
}
