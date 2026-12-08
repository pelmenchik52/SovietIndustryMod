package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.models.ModelTowerBase;
import com.sovietindustry.models.ModelTowerCrane;
import com.sovietindustry.models.ModelTowerScaffold;
import com.sovietindustry.tileentities.TileEntityTowerCrane;
import com.sovietindustry.tileentities.TileEntityTowerScaffold;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

@SideOnly(Side.CLIENT)
public class ItemRenderTowerCraneParts implements IItemRenderer {

    public enum Part {
        SCAFFOLD,
        BASE,
        CRANE_TOP
    }

    private final Part part;
    private final ModelTowerScaffold scaffoldModel = new ModelTowerScaffold();
    private final ModelTowerBase baseModel = new ModelTowerBase();
    private final ModelTowerCrane craneModel = new ModelTowerCrane();

    public ItemRenderTowerCraneParts(Part part) {
        this.part = part;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.INVENTORY
            || type == ItemRenderType.EQUIPPED
            || type == ItemRenderType.EQUIPPED_FIRST_PERSON
            || type == ItemRenderType.ENTITY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_NORMALIZE);

        applyTransform(type);
        renderPart();

        GL11.glDisable(GL11.GL_NORMALIZE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private void applyTransform(ItemRenderType type) {
        switch (part) {
            case SCAFFOLD: {
                // Скафолд ~2.4x3x2.4 блока
                if (type == ItemRenderType.INVENTORY) {
                    GL11.glTranslatef(0.0F, -0.45F, 0.0F);
                    GL11.glRotatef(25.0F, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.24F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                    GL11.glTranslatef(0.45F, 0.15F, 0.45F);
                    GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.22F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED) {
                    GL11.glTranslatef(0.5F, 0.25F, 0.5F);
                    float s = 0.25F;
                    GL11.glScalef(s, s, s);
                } else { // ENTITY
                    float s = 0.22F;
                    GL11.glScalef(s, s, s);
                }
                break;
            }
            case BASE: {
                // Основа ~5x3x5 блоків
                if (type == ItemRenderType.INVENTORY) {
                    GL11.glTranslatef(0.0F, -0.35F, 0.0F);
                    GL11.glRotatef(25.0F, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.16F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                    GL11.glTranslatef(0.45F, 0.15F, 0.45F);
                    GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.15F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED) {
                    GL11.glTranslatef(0.5F, 0.25F, 0.5F);
                    float s = 0.16F;
                    GL11.glScalef(s, s, s);
                } else { // ENTITY
                    float s = 0.15F;
                    GL11.glScalef(s, s, s);
                }
                break;
            }
            case CRANE_TOP: {
                // КБ-674 дуже широкий і високий — в інвентарі трохи зсуваємо вниз і вбік, щоб видно було стрілу та мачту
                if (type == ItemRenderType.INVENTORY) {
                    GL11.glTranslatef(0.05F, -0.45F, 0.0F);
                    GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.024F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                    GL11.glTranslatef(0.55F, 0.05F, 0.55F);
                    GL11.glRotatef(-30.0F, 0.0F, 1.0F, 0.0F);
                    float s = 0.022F;
                    GL11.glScalef(s, s, s);
                } else if (type == ItemRenderType.EQUIPPED) {
                    GL11.glTranslatef(0.5F, 0.2F, 0.5F);
                    float s = 0.025F;
                    GL11.glScalef(s, s, s);
                } else { // ENTITY
                    float s = 0.022F;
                    GL11.glScalef(s, s, s);
                }
                break;
            }
        }
    }

    private void renderPart() {
        switch (part) {
            case SCAFFOLD:
                scaffoldModel.render(TileEntityTowerScaffold.DEFAULT_COLOR);
                break;
            case BASE:
                baseModel.render(TileEntityTowerScaffold.DEFAULT_COLOR);
                break;
            case CRANE_TOP: {
                int c = TileEntityTowerCrane.DEFAULT_COLOR;
                float r = ((c >> 16) & 255) / 255.0F;
                float g = ((c >> 8) & 255) / 255.0F;
                float b = (c & 255) / 255.0F;
                craneModel.render(0.0D, 14.0D, 8.0D, r, g, b, true);
                break;
            }
        }
    }
}