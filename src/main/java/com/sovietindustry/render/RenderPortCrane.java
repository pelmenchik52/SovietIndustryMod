package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.models.ModelCraneAttachments;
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

@SideOnly(Side.CLIENT)
public class RenderPortCrane extends TileEntitySpecialRenderer {

    private static final float[] ANGLE = { 0.0F, -90.0F, 180.0F, 90.0F };
    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    private final ModelPortCrane model = new ModelPortCrane();
    private final ModelCraneAttachments attachments = new ModelCraneAttachments();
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

        renderAttachmentAndLoad(c, phi, theta, hy, partialTicks);
        GL11.glPopMatrix();
    }

    private void renderAttachmentAndLoad(TileEntityPortCrane c, double phi, double theta, double hy, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(PortCraneKin.reach(theta), hy, 0.0D);

        if (c.attachment == TileEntityPortCrane.ATT_BUCKET) {
            boolean hasBlocks = c.carrying && !c.bucketBlocks.isEmpty();
            attachments.renderBucket(c.carrying, hasBlocks, partialTicks);
            if (hasBlocks) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                // центр ковша (стулки висять від шарніра на y=0 і мають висоту 2*BUCKET_R)
                GL11.glTranslated(0.0D, -ModelCraneAttachments.BUCKET_R, 0.0D);
                // dx/dz кластера — світові зсуви, тому скасовуємо поворот крана й стріли
                GL11.glRotatef((float) phi - ANGLE[c.dir & 3], 0.0F, 1.0F, 0.0F);
                GL11.glScaled(0.70D, 0.70D, 0.70D);
                for (TileEntityPortCrane.ClusterEntry entry : c.bucketBlocks) {
                    Block blk = entry.getBlock();
                    if (blk == null) continue;
                    GL11.glPushMatrix();
                    GL11.glTranslated(entry.dx * 0.90D, entry.dy * 0.90D, entry.dz * 0.90D);
                    blockRenderer.renderBlockAsItem(blk, entry.meta, 1.0F);
                    GL11.glPopMatrix();
                }
                GL11.glPopMatrix();
            }
        } else if (c.attachment == TileEntityPortCrane.ATT_CLAW) {
            boolean beam = c.carrying && !c.bucketBlocks.isEmpty();
            Block block = (!beam && c.carrying && c.grabbedPlayerName.isEmpty()) ? c.getCarriedBlock() : null;
            boolean loaded = c.carrying && (beam || block != null || !c.grabbedPlayerName.isEmpty());
            attachments.renderClaw(c.carrying, loaded, partialTicks);
            if (beam) {
                // колоди: лінія блоків у світових осях, верх торкається корпусу клешні
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -0.62D, 0.0D);
                GL11.glRotatef((float) phi - ANGLE[c.dir & 3], 0.0F, 1.0F, 0.0F);
                for (TileEntityPortCrane.ClusterEntry entry : c.bucketBlocks) {
                    Block blk = entry.getBlock();
                    if (blk == null) continue;
                    GL11.glPushMatrix();
                    GL11.glTranslated(entry.dx, entry.dy, entry.dz);
                    blockRenderer.renderBlockAsItem(blk, entry.meta, 1.0F);
                    GL11.glPopMatrix();
                }
                GL11.glPopMatrix();
            }
            if (block != null) {
                GL11.glPushMatrix();
                // верх блока торкається корпусу клешні, пелюстки обхоплюють боки
                GL11.glTranslated(0.0D, -0.62D, 0.0D);
                // блок у клешні лишається осьовим (клешня повернута на CLAW_YAW у моделі)
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                blockRenderer.renderBlockAsItem(block, c.carryMeta, 1.0F);
                GL11.glPopMatrix();
            }
        } else {
            Block block = c.getCarriedBlock();
            if (block != null) {
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -0.5D, 0.0D);
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                blockRenderer.renderBlockAsItem(block, c.carryMeta, 1.0F);
                GL11.glPopMatrix();
            }
        }
        GL11.glPopMatrix();
    }
}
