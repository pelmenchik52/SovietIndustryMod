package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Inventory and in-hand view of the crossing barrier, with the boom raised. */
@SideOnly(Side.CLIENT)
public class ItemRenderBarrier implements IItemRenderer {
    private final boolean left;

    public ItemRenderBarrier(boolean left) {
        this.left = left;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderBarrier.TEXTURE);
        GL11.glPushMatrix();
        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0.0F, -0.55F, 0.0F);
        } else if (type != ItemRenderType.ENTITY) {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
        }
        GL11.glScalef(0.16F, 0.16F, 0.16F);
        RenderBarrier.draw(0.0D, left ? 1 : -1, !left);
        GL11.glPopMatrix();
    }
}
