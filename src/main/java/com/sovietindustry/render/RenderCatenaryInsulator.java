package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityCatenaryInsulator;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** A string of porcelain discs hanging from the top of the block, plus the wires. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryInsulator extends TileEntitySpecialRenderer {
    private static final double ATLAS = 512.0D;
    private static final double[] DARK = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        draw();
        GL11.glPopMatrix();

        LepWireRenderer.render((TileEntityCatenaryInsulator) te, x, y, z);
    }

    static void draw() {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        List<Object> key;
        key = DisplayLists.key("insulator");
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            LepGeo.boxUV(t, 0, 0.97D, 0, 0.1D, 0.03D, 0.1D, DARK, ATLAS);
            LepGeo.boxUV(t, 0, 0.55D, 0, 0.025D, 0.42D, 0.025D, DARK, ATLAS);
            for (int i = 0; i < 4; i++) {
                LepGeo.boxUV(t, 0, 0.32D + i * 0.15D, 0, 0.13D, 0.045D, 0.13D, PORCELAIN, ATLAS);
            }
            LepGeo.boxUV(t, 0, TileEntityCatenaryInsulator.MESSENGER_Y, 0, 0.06D, 0.05D, 0.06D, DARK, ATLAS);
            t.draw();
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
