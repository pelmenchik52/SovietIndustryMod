package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelCraneAttachments;
import com.sovietindustry.models.ModelGantryCrane;
import com.sovietindustry.tileentities.TileEntityCraneController;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Малює портальний кран у поточному положенні, з інтерполяцією між тактами. */
@SideOnly(Side.CLIENT)
public class RenderCraneController extends TileEntitySpecialRenderer {

    /** Поворот навколо Y для напрямів 0 = +X, 1 = +Z, 2 = -X, 3 = -Z. */
    private static final float[] ANGLE = { 0.0F, -90.0F, 180.0F, 90.0F };
    private static final int[] DX = { 1, 0, -1, 0 };
    private static final int[] DZ = { 0, 1, 0, -1 };

    private final ModelGantryCrane model = new ModelGantryCrane();
    private final ModelCraneAttachments attachments = new ModelCraneAttachments();
    private final RenderBlocks blockRenderer = new RenderBlocks();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityCraneController c = (TileEntityCraneController) te;
        if (!c.assembled) return;

        double s = c.prevS + (c.s - c.prevS) * partialTicks;
        double t = c.prevT + (c.t - c.prevT) * partialTicks;
        double h = c.prevH + (c.h - c.prevH) * partialTicks;
        int dir = c.dir & 3;

        // Світло беремо там, де зараз стоїть кран. Сам блок контролера непрозорий, і в його клітинці світла
        // немає, тому за стандартним освітленням TESR кран виходив майже чорним.
        World w = c.getWorldObj();
        if (w != null) {
            int bx = c.xCoord + DX[dir] * (int) Math.round(s);
            int bz = c.zCoord + DZ[dir] * (int) Math.round(s);
            int light = w.getLightBrightnessForSkyBlocks(bx, c.yCoord + 2, bz, 0);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light % 65536), (float) (light / 65536));
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(ANGLE[dir], 0.0F, 1.0F, 0.0F);
        GL11.glTranslated(s, 0.0D, c.centerOffset()); // кран стоїть по центру між рейками, а не там, де контролер
        GL11.glDisable(GL11.GL_CULL_FACE);
        float r = ((c.color >> 16) & 255) / 255.0F;
        float g = ((c.color >> 8) & 255) / 255.0F;
        float b = (c.color & 255) / 255.0F;
        boolean winch = c.attachment == TileEntityCraneController.ATT_WINCH;
        model.render(c.height, c.span(), t, h, r, g, b, winch);
        GL11.glEnable(GL11.GL_CULL_FACE);
        renderAttachmentAndLoad(c, t, h, dir, partialTicks);
        GL11.glPopMatrix();
    }

    /** Насадка й вантаж: початок координат у точці кріплення (низ гака), де верх вантажу торкається насадки. */
    private void renderAttachmentAndLoad(TileEntityCraneController c, double t, double h, int dir, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, c.hookTipLocal(h), t);

        if (c.attachment == TileEntityCraneController.ATT_BUCKET) {
            boolean hasBlocks = c.carrying && !c.bucketBlocks.isEmpty();
            attachments.renderBucket(c.carrying, hasBlocks, partialTicks);
            if (hasBlocks) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -ModelCraneAttachments.BUCKET_R, 0.0D);
                // dx/dz кластера світові, тому скасовуємо поворот крана
                GL11.glRotatef(-ANGLE[dir], 0.0F, 1.0F, 0.0F);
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
        } else if (c.attachment == TileEntityCraneController.ATT_CLAW) {
            boolean beam = c.carrying && !c.bucketBlocks.isEmpty();
            Block block = (!beam && c.carrying && c.grabbedPlayerName.isEmpty()) ? c.getCarriedBlock() : null;
            boolean loaded = c.carrying && (beam || block != null || !c.grabbedPlayerName.isEmpty());
            attachments.renderClaw(c.carrying, loaded, partialTicks);
            if (beam) {
                bindTexture(TextureMap.locationBlocksTexture);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, -0.62D, 0.0D);
                GL11.glRotatef(-ANGLE[dir], 0.0F, 1.0F, 0.0F);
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
