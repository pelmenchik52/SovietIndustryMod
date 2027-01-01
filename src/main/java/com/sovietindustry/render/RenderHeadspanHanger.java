package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityFlexMast;
import com.sovietindustry.tileentities.TileEntityHeadspanHanger;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Dropper, insulator string, inclined tie and contact mast hook of one track, and the wires. */
@SideOnly(Side.CLIENT)
public class RenderHeadspanHanger extends TileEntitySpecialRenderer {
    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityHeadspanHanger h = (TileEntityHeadspanHanger) te;
        double low = h.lower - h.yCoord, up = h.upper - h.yCoord;
        double ux = h.dirX, uz = h.dirZ;

        double wire = low - TileEntityFlexMast.FIXATOR_DROP;
        double msg = h.messengerY() - h.yCoord;
        double[] dark = RenderContactMast.DARK;

        bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D + h.offX, y, z + 0.5D + h.offZ);
        // local X runs along the cables
        GL11.glRotatef((float) -Math.toDegrees(Math.atan2(uz, ux)), 0.0F, 1.0F, 0.0F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // string from the carrying cable, the insulator right under the upper fixing cable,
        // then the rod down to the messenger
        RenderContactMast.line(t, 0, h.top - h.yCoord, 0, up, 0.03D, dark);
        RenderContactMast.insulator(t, 0, up, 0, up - 0.7D);
        RenderContactMast.line(t, 0, up - 0.7D, 0, msg, 0.03D, dark);
        // inclined tie down to the lower cable
        RenderContactMast.line(t, 0, msg, 1.1D, low, 0.03D, dark);
        // the registration hook of the contact mast, hung on the lower cable
        RenderContactMast.line(t, 1.1D, low, 1.1D, wire + 0.14D, 0.06D, dark);
        RenderContactMast.line(t, 1.1D, wire + 0.14D, 0.7D, wire + 0.12D, 0.06D, dark);
        RenderContactMast.line(t, 0.7D, wire + 0.12D, 0, wire, 0.05D, dark);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();

        LepWireRenderer.render(h, x, y, z);
    }
}
