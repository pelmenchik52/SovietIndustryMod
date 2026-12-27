package com.sovietindustry.models;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** Standalone feeder pole: the same mast as on the traction substation, on a concrete footing. */
@SideOnly(Side.CLIENT)
public class ModelFeederPole {
    private static final String[] NAMES = { "lep_steel", "substation_porcelain", "substation_concrete" };

    public void renderAll() {
        for (int part = 0; part < NAMES.length; part++) {
            Minecraft.getMinecraft().renderEngine.bindTexture(
                new ResourceLocation(SovietIndustryMod.MODID, "textures/models/" + NAMES[part] + ".png"));
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (part == 0) ModelTractionSubstation.mast(t, 0.0D, 0.0D, 0.0D, false);
            else if (part == 1) ModelTractionSubstation.mastInsulators(t, 0.0D, 0.0D, false);
            else LepGeo.boxTiled(t, 0.0D, 0.1D, 0.0D, 0.45D, 0.1D, 0.45D, 0.5D);
            t.draw();
        }
    }
}
