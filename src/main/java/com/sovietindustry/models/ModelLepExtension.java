package com.sovietindustry.models;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockLepExtension;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** Ґратчаста секція під анкерно-кутовою опорою: 4 ноги, 2 яруси з хрестовими розкосами й поясами. */
@SideOnly(Side.CLIENT)
public class ModelLepExtension {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final int[][] SIGN = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
    private static final double BEAM_T = 0.055D;

    private final int[] lists = { -1, -1, -1 };

    public void render(int type) {
        Minecraft.getMinecraft().renderEngine.bindTexture(TEXTURE);
        if (lists[type] < 0) {
            lists[type] = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(lists[type], GL11.GL_COMPILE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            build(t, type);
            t.draw();
            GL11.glEndList();
        }
        GL11.glCallList(lists[type]);
    }

    private static double[] corner(int type, int k, double y) {
        double hw = BlockLepExtension.half(type, y);
        return new double[] { SIGN[k & 3][0] * hw, y, SIGN[k & 3][1] * hw };
    }

    private static void beam(Tessellator t, double[] a, double[] b, double th) {
        LepGeo.beam(t, a[0], a[1], a[2], b[0], b[1], b[2], th);
    }

    private static void build(Tessellator t, int type) {
        double legT = type == BlockLepExtension.TYPE_110 ? 0.105D : 0.115D;
        double[] ys = { 0.0D, 1.5D, BlockLepExtension.HEIGHT };
        for (int k = 0; k < 4; k++) {
            beam(t, corner(type, k, 0.0D), corner(type, k, BlockLepExtension.HEIGHT), legT);
            for (int i = 0; i < ys.length - 1; i++) {
                beam(t, corner(type, k, ys[i + 1]), corner(type, k + 1, ys[i + 1]), BEAM_T);
                beam(t, corner(type, k, ys[i]), corner(type, k + 1, ys[i + 1]), BEAM_T);
                beam(t, corner(type, k + 1, ys[i]), corner(type, k, ys[i + 1]), BEAM_T);
            }
            double[] c = corner(type, k, 0.0D);
            LepGeo.box(t, c[0], 0.16D, c[2], 0.24D, 0.16D, 0.24D);
        }
    }
}
