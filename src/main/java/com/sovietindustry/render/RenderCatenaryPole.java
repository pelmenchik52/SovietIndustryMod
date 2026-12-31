package com.sovietindustry.render;

import java.util.List;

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
    /** The same atlas as the 110 kV single-circuit pylon. */
    private static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep110_single.png");
    private static final double[] SHAFT = { 1.0D, 0.0D, 16.0D, 48.0D };
    private static final double[] FOOTING = { 0.0D, 48.0D, 64.0D, 64.0D };
    private static final double ATLAS = 128.0D;
    /** Half width of the pole. */
    public static final double HALF = 0.17D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        draw();
        GL11.glPopMatrix();
    }

    /** A straight square concrete pole on a small footing. */
    static void draw() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        List<Object> key;
        key = DisplayLists.key("catenaryPole");
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            LepGeo.boxUV(t, 0, 0.15D, 0, 0.36D, 0.15D, 0.36D, FOOTING, ATLAS);
            LepGeo.boxUV(t, 0, 0.36D, 0, 0.28D, 0.06D, 0.28D, FOOTING, ATLAS);
            double section = BlockCatenaryPole.HEIGHT / 3.0D;
            for (int i = 0; i < 3; i++) {
                LepGeo.boxUV(t, 0, (i + 0.5D) * section, 0, HALF, section / 2.0D, HALF, SHAFT, ATLAS);
            }
            t.draw();
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
