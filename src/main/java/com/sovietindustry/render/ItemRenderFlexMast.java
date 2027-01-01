package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.CatenaryConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Inventory and in-hand view of the flexible crossbeam tower. */
@SideOnly(Side.CLIENT)
public class ItemRenderFlexMast implements IItemRenderer {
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
        float s = 1.1F / CatenaryConfig.flexMastHeight;
        GL11.glScalef(s, s, s);
        RenderFlexMast.draw(CatenaryConfig.flexMastHeight, -1.0D, 0, new int[0]);
        GL11.glPopMatrix();
    }
}
