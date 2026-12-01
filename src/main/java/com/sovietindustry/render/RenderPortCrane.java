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
import net.minecraft.client.renderer.Tessellator;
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

        renderAttachmentAndLoad(c, phi, theta, hy);
        GL11.glPopMatrix();
    }

    private void renderAttachmentAndLoad(TileEntityPortCrane c, double phi, double theta, double hy) {
        GL11.glPushMatrix();
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(PortCraneKin.reach(theta), hy, 0.0D);

        if (c.attachment == TileEntityPortCrane.ATT_BUCKET) {
            renderBucket(c.carrying);
            if (c.carrying && !c.bucketBlocks.isEmpty()) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -0.55D, 0.0D);
                GL11.glScaled(0.45D, 0.45D, 0.45D);
                for (TileEntityPortCrane.ClusterEntry entry : c.bucketBlocks) {
                    Block blk = entry.getBlock();
                    if (blk == null) continue;
                    GL11.glPushMatrix();
                    GL11.glTranslated(entry.dx * 0.95D, entry.dy * 0.95D, entry.dz * 0.95D);
                    blockRenderer.renderBlockAsItem(blk, entry.meta, 1.0F);
                    GL11.glPopMatrix();
                }
                GL11.glPopMatrix();
            }
        } else if (c.attachment == TileEntityPortCrane.ATT_CLAW) {
            renderClaw(c.carrying);
            if (c.carrying && c.grabbedPlayerName.isEmpty()) {
                Block block = c.getCarriedBlock();
                if (block != null) {
                    GL11.glPushMatrix();
                    GL11.glTranslated(0.0D, -0.65D, 0.0D);
                    bindTexture(TextureMap.locationBlocksTexture);
                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                    blockRenderer.renderBlockAsItem(block, c.carryMeta, 1.0F);
                    GL11.glPopMatrix();
                }
            }
        } else {
            // Стандартна лебідка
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

    private void renderBucket(boolean closed) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        float jawAngle = closed ? 12.0F : 42.0F;

        // Верхня траверса ковша
        drawBox(-0.35D, 0.05D, -0.35D, 0.35D, 0.35D, 0.35D, 0.25F, 0.27F, 0.30F);

        // Ліва та права щелепи
        for (int side = -1; side <= 1; side += 2) {
            GL11.glPushMatrix();
            GL11.glTranslated(side * 0.22D, 0.05D, 0.0D);
            GL11.glRotatef(side * jawAngle, 0.0F, 0.0F, 1.0F);
            // Стінка щелепи
            drawBox(-0.08D, -0.95D, -0.75D, 0.08D, 0.0D, 0.75D, 0.85F, 0.55F, 0.12F);
            // Нижній зубчастий ківш
            drawBox(side > 0 ? -0.65D : -0.08D, -1.02D, -0.75D, side > 0 ? 0.08D : 0.65D, -0.88D, 0.75D, 0.22F, 0.22F, 0.24F);
            GL11.glPopMatrix();
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderClaw(boolean closed) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        float tineAngle = closed ? 18.0F : 45.0F;

        // Гідроциліндр / маточина клешні
        drawBox(-0.32D, -0.05D, -0.32D, 0.32D, 0.38D, 0.32D, 0.24F, 0.26F, 0.28F);

        // 4 лапи клешні
        for (int i = 0; i < 4; i++) {
            GL11.glPushMatrix();
            GL11.glRotatef(i * 90.0F + 45.0F, 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(0.28D, 0.0D, 0.0D);
            GL11.glRotatef(tineAngle, 0.0F, 0.0F, 1.0F);
            drawBox(-0.07D, -0.75D, -0.09D, 0.07D, 0.0D, 0.09D, 0.78F, 0.20F, 0.16F);
            GL11.glTranslated(0.0D, -0.75D, 0.0D);
            GL11.glRotatef(-tineAngle * 1.4F, 0.0F, 0.0F, 1.0F);
            drawBox(-0.06D, -0.55D, -0.07D, 0.06D, 0.0D, 0.07D, 0.22F, 0.22F, 0.24F);
            GL11.glPopMatrix();
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawBox(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b) {
        Tessellator t = Tessellator.instance;
        GL11.glColor4f(r, g, b, 1.0F);
        t.startDrawingQuads();
        // Bottom & Top
        t.addVertex(x1, y1, z1); t.addVertex(x2, y1, z1); t.addVertex(x2, y1, z2); t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z2); t.addVertex(x2, y2, z2); t.addVertex(x2, y2, z1); t.addVertex(x1, y2, z1);
        // Sides
        t.addVertex(x1, y1, z1); t.addVertex(x1, y2, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z2); t.addVertex(x2, y2, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y1, z2);
        t.addVertex(x1, y1, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y2, z1); t.addVertex(x1, y1, z1);
        t.addVertex(x2, y1, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y2, z2); t.addVertex(x2, y1, z2);
        t.draw();
    }
}