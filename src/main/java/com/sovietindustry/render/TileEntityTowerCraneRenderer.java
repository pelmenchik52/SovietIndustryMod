package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelCraneAttachments;
import com.sovietindustry.models.ModelTowerCrane;
import com.sovietindustry.tileentities.TileEntityPortCrane;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

/** Малює баштовий кран, насадку на тросі й вантаж. Розташування насадки й вантажу те саме, що в портового крана. */
@SideOnly(Side.CLIENT)
public class TileEntityTowerCraneRenderer extends TileEntitySpecialRenderer {

    private final ModelTowerCrane model = new ModelTowerCrane();
    private final ModelCraneAttachments attachments = new ModelCraneAttachments();
    private final RenderBlocks blockRenderer = new RenderBlocks();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float pt) {
        TileEntityTowerCrane te = (TileEntityTowerCrane) tile;
        double phi = te.prevPhi + (te.phi - te.prevPhi) * pt;
        double trol = te.prevTrol + (te.trol - te.prevTrol) * pt;
        double rope = te.prevRope + (te.rope - te.prevRope) * pt;
        int c = te.color;
        float r = ((c >> 16) & 255) / 255.0F;
        float g = ((c >> 8) & 255) / 255.0F;
        float b = (c & 255) / 255.0F;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        RenderHelper.enableStandardItemLighting();
        model.render(phi, trol, rope, r, g, b, te.attachment == TileEntityTowerCrane.ATT_WINCH);
        renderAttachmentAndLoad(te, phi, trol, rope, pt);
        GL11.glPopMatrix();
    }

    /**
     * Початок координат у точці кріплення вантажу (низ гака або низ корпусу насадки), стріла вздовж +X.
     * Світові зсуви кластера (dx/dz) відновлюємо поворотом на +phi, як у портового крана.
     */
    private void renderAttachmentAndLoad(TileEntityTowerCrane c, double phi, double trol, double rope, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glRotatef((float) -phi, 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(trol, c.hookTipLocal(rope), 0.0D);

        if (c.attachment == TileEntityTowerCrane.ATT_BUCKET) {
            boolean hasBlocks = c.carrying && !c.bucketBlocks.isEmpty();
            attachments.renderBucket(c.carrying, hasBlocks, partialTicks);
            if (hasBlocks) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -ModelCraneAttachments.BUCKET_R, 0.0D);
                GL11.glRotatef((float) phi, 0.0F, 1.0F, 0.0F);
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
        } else if (c.attachment == TileEntityTowerCrane.ATT_CLAW) {
            boolean beam = c.carrying && !c.bucketBlocks.isEmpty();
            Block block = (!beam && c.carrying && c.grabbedPlayerName.isEmpty()) ? c.getCarriedBlock() : null;
            boolean loaded = c.carrying && (beam || block != null || !c.grabbedPlayerName.isEmpty());
            attachments.renderClaw(c.carrying, loaded, partialTicks);
            if (beam) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -0.62D, 0.0D);
                GL11.glRotatef((float) phi, 0.0F, 1.0F, 0.0F);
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
                GL11.glTranslated(0.0D, -0.62D, 0.0D);
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                blockRenderer.renderBlockAsItem(block, c.carryMeta, 1.0F);
                GL11.glPopMatrix();
            }
        } else {
            // звичайний гак: куб 1x1x1, верх якого впритул під нижньою точкою гака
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
