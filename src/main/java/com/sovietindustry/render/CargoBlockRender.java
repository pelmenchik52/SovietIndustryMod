package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;

/**
 * Draws a block hanging on a crane. Rotated pillars (logs) are drawn upright and then turned with GL,
 * because renderBlockAsItem ignores the log axis bits and does not rotate the bark texture.
 */
@SideOnly(Side.CLIENT)
public final class CargoBlockRender {
    private CargoBlockRender() {
    }

    public static void render(RenderBlocks renderer, Block block, int meta) {
        int orient = meta & 12;
        if (block.getRenderType() == 31 && orient != 0) {
            GL11.glPushMatrix();
            if (orient == 4) {
                GL11.glRotatef(90.0F, 0.0F, 0.0F, 1.0F);
            } else {
                GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
            }
            renderer.renderBlockAsItem(block, meta & 3, 1.0F);
            GL11.glPopMatrix();
        } else {
            renderer.renderBlockAsItem(block, meta, 1.0F);
        }
    }
}
