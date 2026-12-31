package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntityCatenaryTopArm;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** A post on the girder with a short arm at the top and a hanging insulator. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryTopArm extends TileEntitySpecialRenderer {
    private static final ResourceLocation STEEL =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final double[] UV = { 0.0D, 0.0D, 16.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ARM_Y = 1.0D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityCatenaryTopArm arm = (TileEntityCatenaryTopArm) te;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-arm.angle, 0.0F, 1.0F, 0.0F);
        draw();
        GL11.glPopMatrix();

        LepWireRenderer.render(arm, x, y, z);
    }

    static void draw() {
        double tip = TileEntityCatenaryTopArm.TIP_X;
        double wire = TileEntityCatenaryTopArm.FEEDER_Y;
        // the top of the girder is a little below the bottom of this block
        double base = RenderCatenaryTruss.HEIGHT - 1.0D;
        double half = RenderCatenaryTruss.WIDTH / 2.0D;
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        Minecraft.getMinecraft().getTextureManager().bindTexture(STEEL);
        List<Object> key;
        key = DisplayLists.key("topArm");
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            // plate across both top chords, post, arm and knee brace
            LepGeo.boxUV(t, 0, base + 0.025D, 0, 0.1D, 0.025D, half, UV, 16.0D);
            LepGeo.beamUV(t, 0, base, 0, 0, ARM_Y + 0.04D, 0, 0.08D, UV, 16.0D);
            LepGeo.beamUV(t, 0, ARM_Y, 0, tip - 0.04D, ARM_Y, 0, 0.06D, UV, 16.0D);
            LepGeo.beamUV(t, 0, ARM_Y - 0.25D, 0, -0.25D, ARM_Y, 0, 0.035D, UV, 16.0D);
            LepGeo.beamUV(t, tip, ARM_Y, 0, tip, wire, 0, 0.03D, UV, 16.0D);
            t.draw();
            DisplayLists.end(key);
        }

        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderContactMast.TEXTURE);
        key = DisplayLists.key("topArmInsulator");
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            for (int i = 0; i < 3; i++) {
                LepGeo.boxUV(t, tip, wire + 0.08D + i * 0.1D, 0, 0.09D, 0.03D, 0.09D, PORCELAIN, 512.0D);
            }
            t.draw();
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
