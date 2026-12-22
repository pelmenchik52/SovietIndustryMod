package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.CatenaryConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Inventory and in-hand view of the contact mast. */
@SideOnly(Side.CLIENT)
public class ItemRenderContactMast implements IItemRenderer {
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
        float s = 1.1F / CatenaryConfig.mastHeight;
        GL11.glScalef(s, s, s);
        GL11.glTranslated(CatenaryConfig.wireOffset() / 2.0D, 0.0D, 0.0D);
        RenderContactMast.draw(CatenaryConfig.mastHeight, CatenaryConfig.wireHeight, CatenaryConfig.wireOffset());
        GL11.glPopMatrix();
    }
}
