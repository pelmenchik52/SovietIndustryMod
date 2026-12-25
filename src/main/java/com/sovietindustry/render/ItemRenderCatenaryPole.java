package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Inventory and in-hand view of the crossbeam pole. */
@SideOnly(Side.CLIENT)
public class ItemRenderCatenaryPole implements IItemRenderer {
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
        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderContactMast.TEXTURE);
        GL11.glPushMatrix();
        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0.0F, -0.5F, 0.0F);
        } else if (type != ItemRenderType.ENTITY) {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
        }
        GL11.glScalef(0.12F, 0.12F, 0.12F);
        RenderCatenaryPole.draw();
        GL11.glPopMatrix();
    }
}
