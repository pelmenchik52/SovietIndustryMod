package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityFlexMast;
import com.sovietindustry.tileentities.TileEntityHeadspanHanger;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Dropper, insulator string, inclined tie and curved fixator of one track, and the wires. */
@SideOnly(Side.CLIENT)
public class RenderHeadspanHanger extends TileEntitySpecialRenderer {
    private static final double[] STEEL = { 16.0D, 0.0D, 32.0D, 16.0D };
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ATLAS = 512.0D;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityHeadspanHanger h = (TileEntityHeadspanHanger) te;
        double low = h.lower - h.yCoord, up = h.upper - h.yCoord;
        double ux = h.dirX, uz = h.dirZ;

        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D + h.offX, y, z + 0.5D + h.offZ);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // vertical string from the carrying cable down to the upper fixing cable
        LepGeo.beamUV(t, 0, up, 0, 0, h.top - h.yCoord, 0, 0.022D, STEEL, ATLAS);
        // insulator string under it
        double bottom = up - TileEntityHeadspanHanger.INSULATOR;
        LepGeo.beamUV(t, 0, bottom, 0, 0, up, 0, 0.03D, STEEL, ATLAS);
        for (int i = 0; i < 3; i++) {
            LepGeo.boxUV(t, 0, bottom + 0.1D + i * 0.11D, 0, 0.085D, 0.035D, 0.085D, PORCELAIN, ATLAS);
        }
        // inclined tie from the insulator to the lower cable
        double ax = ux * 0.8D, az = uz * 0.8D;
        LepGeo.beamUV(t, 0, bottom, 0, ax, low, az, 0.025D, STEEL, ATLAS);
        // curved fixator from the lower cable down to the contact wire
        double wire = low - TileEntityFlexMast.FIXATOR_DROP;
        LepGeo.beamUV(t, ax, low, az, ax * 0.75D, low - 0.2D, az * 0.75D, 0.045D, STEEL, ATLAS);
        LepGeo.beamUV(t, ax * 0.75D, low - 0.2D, az * 0.75D, ax * 0.4D, low - 0.29D, az * 0.4D, 0.045D, STEEL, ATLAS);
        LepGeo.beamUV(t, ax * 0.4D, low - 0.29D, az * 0.4D, 0, wire, 0, 0.045D, STEEL, ATLAS);
        LepGeo.boxUV(t, 0, wire + 0.03D, 0, 0.04D, 0.04D, 0.04D, STEEL, ATLAS);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();

        LepWireRenderer.render(h, x, y, z);
    }
}
