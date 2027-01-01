package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.items.ItemWireCoil;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;

/** Shows the click zone of a crossarm while the wire coil is in hand. */
@SideOnly(Side.CLIENT)
final class AimOutline {
    private AimOutline() {
    }

    /** Called with the matrix at the support's block centre and rotated by its angle. */
    static void draw(double[] box, double raise) {
        ItemStack held = Minecraft.getMinecraft().thePlayer.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemWireCoil)) return;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        RenderGlobal.drawOutlinedBoundingBox(AxisAlignedBB.getBoundingBox(
            box[0], box[1] + raise, box[2], box[3], box[4] + raise, box[5]), 0xFFCC00);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
