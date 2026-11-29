package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.models.ModelPortCrane;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Малює портовий кран у поточному положенні з інтерполяцією між тактами. */
@SideOnly(Side.CLIENT)
public class RenderPortCrane extends TileEntitySpecialRenderer {

    private static final float[] ANGLE = { 0.0F, -90.0F, 180.0F, 90.0F };
    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    private final ModelPortCrane model = new ModelPortCrane();
    private final RenderBlocks blockRenderer = new RenderBlocks();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityPortCrane c = (TileEntityPortCrane) te;
        if (!c.assembled) return;

        double s = c.prevS + (c.s - c.prevS) * partialTicks;
        double phi = c.prevPhi + (c.phi - c.prevPhi) * partialTicks;
        double theta = c.prevTheta + (c.theta - c.prevTheta) * partialTicks;
        double hy = c.prevHy + (c.hy - c.prevHy) * partialTicks;
        int dir = c.dir & 3;

        World w = c.getWorldObj();
        if (w != null) {
            int bx = c.xCoord + DX[dir] * (int) Math.round(s);
            int bz = c.zCoord + DZ[dir] * (int) Math.round(s);
            int light = w.getLightBrightnessForSkyBlocks(bx, c.yCoord + 2, bz, 0);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light % 65536), (float) (light / 65536));
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        // вигляд з кабіни від першої особи: стіни кабіни не малюємо, щоб було видно назовні
        Minecraft mc = Minecraft.getMinecraft();
        boolean cabOpen = false;
        if (mc.thePlayer != null && mc.thePlayer.ridingEntity instanceof EntityPortCraneSeat && mc.gameSettings.thirdPersonView == 0) {
            EntityPortCraneSeat seat = (EntityPortCraneSeat) mc.thePlayer.ridingEntity;
            cabOpen = seat.cx() == c.xCoord && seat.cy() == c.yCoord && seat.cz() == c.zCoord;
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(ANGLE[dir], 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(s, 0.0D, c.centerOffset());
        GL11.glDisable(GL11.GL_CULL_FACE);
        float r = ((c.color >> 16) & 255) / 255.0F;
        float g = ((c.color >> 8) & 255) / 255.0F;
        float b = (c.color & 255) / 255.0F;
        model.render(c.span(), phi, theta, hy, r, g, b, cabOpen);
        GL11.glEnable(GL11.GL_CULL_FACE);
        renderLoad(c, phi, theta, hy);
        GL11.glPopMatrix();
    }

    /** Блок на гаку: куб 1x1x1, верх якого впритул під нижньою точкою гака. */
    private void renderLoad(TileEntityPortCrane c, double phi, double theta, double hy) {
        Block block = c.getCarriedBlock();
        if (block == null) return;
        GL11.glPushMatrix();
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(PortCraneKin.reach(theta), hy - 0.5D, 0.0D);
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        blockRenderer.renderBlockAsItem(block, c.carryMeta, 1.0F);
        GL11.glPopMatrix();
    }
}
