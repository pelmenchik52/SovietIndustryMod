package com.sovietindustry.render;

import com.sovietindustry.models.ModelGantryKKS10;
import com.sovietindustry.tileentities.TileEntityCraneController;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renderer of the KKS-10 gantry crane: same placement, lighting, colour and load rendering as the gantry crane, own model. */
@SideOnly(Side.CLIENT)
public class RenderCraneKKS10 extends RenderCraneController {
    private final ModelGantryKKS10 kksModel = new ModelGantryKKS10();

    @Override
    protected void drawModel(TileEntityCraneController c, double t, double h, float r, float g, float b, boolean winch) {
        kksModel.render(c.height, c.span(), t, h, r, g, b, winch);
    }
}
