package com.sovietindustry.render;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.models.ModelLep110Angle;
import com.sovietindustry.models.ModelLep110v1;
import com.sovietindustry.models.ModelLep110x2;
import com.sovietindustry.models.ModelLep330;
import com.sovietindustry.models.ModelLep330Tall;
import com.sovietindustry.models.ModelLep500;
import com.sovietindustry.models.ModelLep750;
import com.sovietindustry.models.ModelSubstation110kV;
import com.sovietindustry.models.ModelSubstation330kV;
import com.sovietindustry.models.ModelSubstation500kV;
import com.sovietindustry.models.ModelSubstation750kV;
import com.sovietindustry.models.ModelPortal750;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

/** Item renderer of pylons, substations and the portal. */
@SideOnly(Side.CLIENT)
public class ItemRenderLepPylon implements IItemRenderer {
    private static final ResourceLocation TEX_V1 =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep110_single.png");
    private static final ResourceLocation TEX_ANGLE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");

    private static final ModelLep110v1 modelV1 = new ModelLep110v1();
    private static final ModelLep110Angle modelAngle = new ModelLep110Angle();
    public static final int KIND_X2 = 3;
    public static final int KIND_X2_ANGLE = 4;
    public static final int KIND_330 = 5;
    public static final int KIND_330_ANGLE = 6;
    public static final int KIND_SUBSTATION_330 = 7;
    public static final int KIND_750 = 8;
    public static final int KIND_750_ANGLE = 9;
    public static final int KIND_SUBSTATION_750 = 10;
    public static final int KIND_750_SINGLE = 11;
    public static final int KIND_750_SINGLE_LEFT = 12;
    public static final int KIND_750_SINGLE_RIGHT = 13;
    public static final int KIND_500 = 14;
    public static final int KIND_500_ANGLE = 15;
    public static final int KIND_SUBSTATION_500 = 16;
    public static final int KIND_500_SINGLE = 17;
    public static final int KIND_500_SINGLE_SIDE = 18;
    public static final int KIND_PORTAL_750 = 19;
    public static final int KIND_330_TALL = 20;

    private static final ModelSubstation330kV modelSubstation330 = new ModelSubstation330kV();
    private static final ModelSubstation750kV modelSubstation750 = new ModelSubstation750kV();
    private static final ModelPortal750 modelPortal750 = new ModelPortal750();
    private static final ModelSubstation500kV modelSubstation500 = new ModelSubstation500kV();

    private static final ModelLep330 model330 = new ModelLep330(false);
    private static final ModelLep330 model330Angle = new ModelLep330(true);
    private static final ModelLep330Tall model330Tall = new ModelLep330Tall();

    private static final ModelLep500 model500 = new ModelLep500();
    private static final ModelLep500 model500Angle = new ModelLep500(true);
    private static final ModelLep500 model500Single = new ModelLep500(0);
    private static final ModelLep500 model500SingleSide = new ModelLep500(1);
    private static final ModelLep750 model750 = new ModelLep750(false);
    private static final ModelLep750 model750Angle = new ModelLep750(true);
    private static final ModelLep750 model750Single = new ModelLep750(true, true, 0);
    private static final ModelLep750 model750SingleLeft = new ModelLep750(true, true, -1);
    private static final ModelLep750 model750SingleRight = new ModelLep750(true, true, 1);

    private static final ModelLep110x2 modelX2 = new ModelLep110x2(false);
    private static final ModelLep110x2 modelX2Angle = new ModelLep110x2(true);
    private int x2Kind = 0;
    private final boolean isAngle;
    private final boolean isSubstation;
    private static final ModelSubstation110kV modelSubstation = new ModelSubstation110kV();

    public ItemRenderLepPylon(boolean isAngle) {
        this(isAngle, false);
    }

    public ItemRenderLepPylon(boolean isAngle, boolean isSubstation) {
        this.isAngle = isAngle;
        this.isSubstation = isSubstation;
    }

    public ItemRenderLepPylon(int kind) {
        this(false, false);
        this.x2Kind = kind;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return type != ItemRenderType.INVENTORY;
    }

    private String iconName() {
        switch (x2Kind) {
            case KIND_X2: return "lep110x2";
            case KIND_X2_ANGLE: return "lep110x2Angle";
            case KIND_330: return "lep330";
            case KIND_330_ANGLE: return "lep330Angle";
            case KIND_330_TALL: return "lep330Tall";
            case KIND_SUBSTATION_330: return "substation330kV";
            case KIND_750: return "lep750";
            case KIND_750_ANGLE: return "lep750Angle";
            case KIND_SUBSTATION_750: return "substation750kV";
            case KIND_PORTAL_750: return "portal750";
            case KIND_750_SINGLE: return "lep750Single";
            case KIND_750_SINGLE_LEFT: return "lep750SingleLeft";
            case KIND_750_SINGLE_RIGHT: return "lep750SingleRight";
            case KIND_500: return "lep500";
            case KIND_500_ANGLE: return "lep500Angle";
            case KIND_SUBSTATION_500: return "substation500kV";
            case KIND_500_SINGLE: return "lep500Single";
            case KIND_500_SINGLE_SIDE: return "lep500SingleSide";
            default:
                if (isSubstation) return "substation110kV";
                return isAngle ? "lep110Angle" : "lep110v1";
        }
    }

    private static final java.util.Map<String, ResourceLocation> ICONS = new java.util.HashMap<String, ResourceLocation>();

    private static ResourceLocation icon(String name) {
        ResourceLocation rl = ICONS.get(name);
        if (rl == null) {
            rl = new ResourceLocation(SovietIndustryMod.MODID, "textures/items/lep/" + name + ".png");
            ICONS.put(name, rl);
        }
        return rl;
    }

    private void renderInventoryIcon() {
        Minecraft.getMinecraft().renderEngine.bindTexture(icon(iconName()));
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(0.0D, 16.0D, 0.0D, 0.0D, 1.0D);
        t.addVertexWithUV(16.0D, 16.0D, 0.0D, 1.0D, 1.0D);
        t.addVertexWithUV(16.0D, 0.0D, 0.0D, 1.0D, 0.0D);
        t.addVertexWithUV(0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
        t.draw();
        if (!blend) GL11.glDisable(GL11.GL_BLEND);
        if (lit) GL11.glEnable(GL11.GL_LIGHTING);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (type == ItemRenderType.INVENTORY) {
            GL11.glPushMatrix();
            renderInventoryIcon();
            GL11.glPopMatrix();
            return;
        }
        GL11.glPushMatrix();

        if (x2Kind == KIND_SUBSTATION_330) {
            applySubstation330Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            modelSubstation330.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_PORTAL_750) {
            applySubstation750Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            modelPortal750.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_SUBSTATION_750) {
            applySubstation750Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            modelSubstation750.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_SUBSTATION_500) {
            applySubstation750Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            modelSubstation500.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_500) {
            apply750Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            model500.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_500_SINGLE || x2Kind == KIND_500_SINGLE_SIDE) {
            apply750Transform(type);
            GL11.glScalef(2.2F, 2.2F, 2.2F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            (x2Kind == KIND_500_SINGLE_SIDE ? model500SingleSide : model500Single).renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_500_ANGLE) {
            apply750Transform(type);
            GL11.glScalef(1.1F, 1.1F, 1.1F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            model500Angle.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        boolean singleKind = x2Kind == KIND_750_SINGLE || x2Kind == KIND_750_SINGLE_LEFT || x2Kind == KIND_750_SINGLE_RIGHT;
        if (x2Kind == KIND_750 || x2Kind == KIND_750_ANGLE || singleKind) {
            apply750Transform(type);
            if (singleKind) GL11.glScalef(2.2F, 2.2F, 2.2F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            (x2Kind == KIND_750_SINGLE_LEFT ? model750SingleLeft
                : x2Kind == KIND_750_SINGLE_RIGHT ? model750SingleRight
                : x2Kind == KIND_750_SINGLE ? model750Single
                : x2Kind == KIND_750_ANGLE ? model750Angle : model750).renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_330_TALL) {
            apply330Transform(type);
            GL11.glScalef(0.47F, 0.47F, 0.47F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            model330Tall.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind == KIND_330 || x2Kind == KIND_330_ANGLE) {
            apply330Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            (x2Kind == KIND_330_ANGLE ? model330Angle : model330).renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (x2Kind != 0) {
            applyX2Transform(type);
            GL11.glDisable(GL11.GL_CULL_FACE);
            (x2Kind == KIND_X2_ANGLE ? modelX2Angle : modelX2).renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
            return;
        }

        if (isSubstation) {
            applySubstationTransform(type);
            modelSubstation.renderAll();
            GL11.glPopMatrix();
            return;
        }

        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.58F, 0.0F);
                GL11.glScalef(0.085F, 0.085F, 0.085F);
                GL11.glRotatef(25.0F, 0.0F, 1.0F, 0.0F);
                break;

            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.11F, 0.11F, 0.11F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;

            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.10F, 0.10F, 0.10F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;

            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.09F, 0.09F, 0.09F);
                break;

            default:
                GL11.glScalef(0.09F, 0.09F, 0.09F);
                break;
        }

        if (isAngle) {
            Minecraft.getMinecraft().renderEngine.bindTexture(TEX_ANGLE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            modelAngle.renderAll();
            GL11.glEnable(GL11.GL_CULL_FACE);
        } else {
            Minecraft.getMinecraft().renderEngine.bindTexture(TEX_V1);
            GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
            modelV1.renderAll();
        }

        GL11.glPopMatrix();
    }

    private static void applySubstationTransform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.50F, 0.0F);
                GL11.glScalef(0.115F, 0.115F, 0.115F);
                GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.09F, 0.09F, 0.09F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.08F, 0.08F, 0.08F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.07F, 0.07F, 0.07F);
                break;
            default:
                GL11.glScalef(0.07F, 0.07F, 0.07F);
                break;
        }
    }

    private static void applySubstation330Transform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.50F, 0.0F);
                GL11.glScalef(0.092F, 0.092F, 0.092F);
                GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.075F, 0.075F, 0.075F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.068F, 0.068F, 0.068F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.058F, 0.058F, 0.058F);
                break;
            default:
                GL11.glScalef(0.058F, 0.058F, 0.058F);
                break;
        }
    }

    private static void applySubstation750Transform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.50F, 0.0F);
                GL11.glScalef(0.040F, 0.040F, 0.040F);
                GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.033F, 0.033F, 0.033F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.030F, 0.030F, 0.030F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.026F, 0.026F, 0.026F);
                break;
            default:
                GL11.glScalef(0.026F, 0.026F, 0.026F);
                break;
        }
    }

    private static void apply750Transform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.48F, 0.0F);
                GL11.glScalef(0.011F, 0.011F, 0.011F);
                GL11.glRotatef(25.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.012F, 0.012F, 0.012F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.013F, 0.013F, 0.013F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.012F, 0.012F, 0.012F);
                break;
            default:
                GL11.glScalef(0.012F, 0.012F, 0.012F);
                break;
        }
    }

    private static void apply330Transform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.52F, 0.0F);
                GL11.glScalef(0.055F, 0.055F, 0.055F);
                GL11.glRotatef(25.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.07F, 0.07F, 0.07F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.064F, 0.064F, 0.064F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.058F, 0.058F, 0.058F);
                break;
            default:
                GL11.glScalef(0.058F, 0.058F, 0.058F);
                break;
        }
    }

    private static void applyX2Transform(ItemRenderType type) {
        switch (type) {
            case INVENTORY:
                GL11.glTranslatef(0.0F, -0.58F, 0.0F);
                GL11.glScalef(0.068F, 0.068F, 0.068F);
                GL11.glRotatef(25.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED:
                GL11.glTranslatef(0.5F, 0.15F, 0.5F);
                GL11.glScalef(0.088F, 0.088F, 0.088F);
                GL11.glRotatef(35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(0.55F, 0.05F, 0.45F);
                GL11.glScalef(0.08F, 0.08F, 0.08F);
                GL11.glRotatef(-35.0F, 0.0F, 1.0F, 0.0F);
                break;
            case ENTITY:
                GL11.glTranslatef(0.0F, -0.25F, 0.0F);
                GL11.glScalef(0.072F, 0.072F, 0.072F);
                break;
            default:
                GL11.glScalef(0.072F, 0.072F, 0.072F);
                break;
        }
    }
}
