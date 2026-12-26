package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTractionSubstation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Inventory and in-hand view of the traction substation. */
@SideOnly(Side.CLIENT)
public class ItemRenderTractionSubstation implements IItemRenderer {
    private final ModelTractionSubstation model = new ModelTractionSubstation();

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
        GL11.glPushMatrix();
        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0.0F, -0.35F, 0.0F);
        } else if (type != ItemRenderType.ENTITY) {
            GL11.glTranslatef(0.5F, 0.0F, 0.5F);
        }
        GL11.glScalef(0.085F, 0.085F, 0.085F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        model.renderAll();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }
}
