package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelLepExtension;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

/** Item renderer of the pylon extension section. */
@SideOnly(Side.CLIENT)
public class ItemRenderLepExtension implements IItemRenderer {
    private final ModelLepExtension model = new ModelLepExtension();
    private final int type;

    public ItemRenderLepExtension(int type) {
        this.type = type;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType renderType) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType renderType, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType renderType, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        float s = 0.14F;
        if (renderType == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(0.0F, -0.3F, 0.0F);
            s = 0.19F;
        } else if (renderType == ItemRenderType.EQUIPPED || renderType == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            GL11.glTranslatef(0.5F, 0.25F, 0.5F);
        }
        GL11.glScalef(s, s, s);
        model.render(type);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }
}
