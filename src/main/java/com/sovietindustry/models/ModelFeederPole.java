package com.sovietindustry.models;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.DisplayLists;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** Standalone feeder pole: the same mast as on the traction substation, on a concrete footing. */
@SideOnly(Side.CLIENT)
public class ModelFeederPole {
    private static final ResourceLocation[] TEXTURES = {
        texture("lep_steel"), texture("substation_porcelain"), texture("substation_concrete")
    };

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(SovietIndustryMod.MODID, "textures/models/" + name + ".png");
    }

    public void renderAll() {
        for (int part = 0; part < TEXTURES.length; part++) {
            Minecraft.getMinecraft().renderEngine.bindTexture(TEXTURES[part]);
            List<Object> key = DisplayLists.key("feederPole", part);
            if (DisplayLists.call(key)) continue;
            DisplayLists.begin(key);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (part == 0) ModelTractionSubstation.mast(t, 0.0D, 0.0D, 0.0D, false);
            else if (part == 1) ModelTractionSubstation.mastInsulators(t, 0.0D, 0.0D, false);
            else LepGeo.boxTiled(t, 0.0D, 0.1D, 0.0D, 0.45D, 0.1D, 0.45D, 0.5D);
            t.draw();
            DisplayLists.end(key);
        }
    }
}
