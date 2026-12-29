package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCatenaryPole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Square concrete pole of a rigid crossbeam. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryPole extends TileEntitySpecialRenderer {
    private static final ResourceLocation CONCRETE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_concrete_pole.png");
    /** Inner part of the texture, without its darker edges. */
    private static final double[] UV = { 2.0D, 2.0D, 8.0D, 16.0D };
    /** Half width of the pole. */
    public static final double HALF = 0.17D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        draw();
        GL11.glPopMatrix();
    }

    /** A straight square concrete pole, nothing else. */
    static void draw() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(CONCRETE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < BlockCatenaryPole.HEIGHT; i++) {
            LepGeo.boxUV(t, 0, i + 0.5D, 0, HALF, 0.5D, HALF, UV, 16.0D);
        }
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
