package com.sovietindustry.models;

import static com.sovietindustry.crane.TowerCraneGeo.*;
import static com.sovietindustry.crane.TowerBaseGeo.*;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** 3D model of the tower crane base. */
@SideOnly(Side.CLIENT)
public class ModelTowerBase {
    private static final ResourceLocation TEX_PAINT =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_paint.png");
    private static final ResourceLocation TEX_DARK =
            new ResourceLocation(SovietIndustryMod.MODID, "textures/models/crane_dark.png");

    private static final float GR = 0.54F, GG = 0.59F, GB = 0.63F;

    private static final int L_PAINT = 0, L_DARK = 1, L_PLATES = 2, L_COUNT = 3;

    private static final int DOOR_EDGE = 3;

    private static double cageTop() {
        return stackTop() + 0.25D;
    }

    private int lists = -1;

    public void render(int color) {
        Minecraft mc = Minecraft.getMinecraft();
        if (lists < 0) build();
        mc.renderEngine.bindTexture(TEX_PAINT);
        GL11.glColor3f(((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F);
        GL11.glCallList(lists + L_PAINT);
        GL11.glColor3f(GR, GG, GB);
        GL11.glCallList(lists + L_PLATES);
        mc.renderEngine.bindTexture(TEX_DARK);
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glCallList(lists + L_DARK);
    }

    private void build() {
        lists = GLAllocation.generateDisplayLists(L_COUNT);
        for (int i = 0; i < L_COUNT; i++) {
            GL11.glNewList(lists + i, GL11.GL_COMPILE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (i == L_PAINT) paint(t);
            else if (i == L_DARK) dark(t);
            else plates(t);
            t.draw();
            GL11.glEndList();
        }
    }

    private static void paint(Tessellator t) {
        shaft(t);
        platform(t);
        braces(t);
        topDeck(t);
    }

    private static void topDeck(Tessellator t) {
        for (double[] b : deckBoxes(BASE_BLOCKS)) {
            LepGeo.box(t, (b[0] + b[3]) * 0.5D, (b[1] + b[4]) * 0.5D, (b[2] + b[5]) * 0.5D,
                    (b[3] - b[0]) * 0.5D, (b[4] - b[1]) * 0.5D, (b[5] - b[2]) * 0.5D);
        }
    }

    private static void shaft(Tessellator t) {
        final double h = SCAF_HW, top = BASE_BLOCKS;
        double[] sx = { 1, 1, -1, -1 }, sz = { 1, -1, -1, 1 };
        double[] ys = new double[BASE_BLOCKS + 1];
        ys[0] = BASE_DECK_TOP;
        for (int k = 1; k <= BASE_BLOCKS; k++) ys[k] = k;

        for (int c = 0; c < 4; c++) {
            LepGeo.beam(t, sx[c] * h, ys[0], sz[c] * h, sx[c] * h, top, sz[c] * h, 0.13D);
        }
        for (int k = 0; k <= BASE_BLOCKS; k++) {
            double y = k == 0 ? ys[0] + 0.04D : (k == BASE_BLOCKS ? top - 0.035D : k);
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) & 3;
                if (c == DOOR_EDGE && k > 0) continue;
                LepGeo.beam(t, sx[c] * h, y, sz[c] * h, sx[d] * h, y, sz[d] * h, 0.07D);
            }
            if (k == BASE_BLOCKS) break;
            double y1 = ys[k], y2 = ys[k + 1];
            for (int c = 0; c < 4; c++) {
                if (c == DOOR_EDGE) continue;
                int d = (c + 1) & 3;
                if (((k + c) & 1) == 0) {
                    LepGeo.beam(t, sx[c] * h, y1, sz[c] * h, sx[d] * h, y2, sz[d] * h, 0.06D);
                } else {
                    LepGeo.beam(t, sx[d] * h, y1, sz[d] * h, sx[c] * h, y2, sz[c] * h, 0.06D);
                }
            }
        }
    }

    private static void platform(Tessellator t) {
        final double e = BASE_HW - 0.07D, y = 0.18D;
        LepGeo.beam(t,  e, y, -e,  e, y,  e, 0.14D);
        LepGeo.beam(t, -e, y, -e, -e, y,  e, 0.14D);
        LepGeo.beam(t, -e, y, -e,  e, y, -e, 0.14D);
        LepGeo.beam(t, -e, y,  e,  e, y,  e, 0.14D);
        for (int k = -1; k <= 1; k++) {
            LepGeo.beam(t, -e, y, k * 1.25D, e, y, k * 1.25D, 0.12D);
            LepGeo.beam(t, k * 1.25D, y, -e, k * 1.25D, y, e, 0.12D);
        }
        LepGeo.box(t, 0.0D, BASE_DECK_TOP - 0.012D, 0.0D, BASE_HW, 0.012D, BASE_HW);
    }

    private static void braces(Tessellator t) {
        final double h = SCAF_HW;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, sx * (PLATE_X1 - 0.04D), cageTop(), sz * (PLATE_Z + 0.04D),
                               sx * h, BASE_BLOCKS - 0.25D, sz * h, 0.12D);
            }
        }
    }

    private static void dark(Tessellator t) {
        legs(t);
        cages(t);
        ladder(t);
    }

    private static void legs(Tessellator t) {
        final double e = BASE_HW - 0.07D;
        double[][] pos = { { e, e }, { e, -e }, { -e, e }, { -e, -e }, { e, 0 }, { -e, 0 }, { 0, e }, { 0, -e } };
        for (double[] p : pos) {
            LepGeo.box(t, p[0], 0.03D, p[1], 0.24D, 0.03D, 0.24D);
            LepGeo.beam(t, p[0], 0.06D, p[1], p[0], 0.12D, p[1], 0.12D);
        }
    }

    private static void cages(Tessellator t) {
        final double top = cageTop(), zc = PLATE_Z + 0.04D, xa = PLATE_X0 + 0.04D, xb = PLATE_X1 - 0.04D;
        for (int s = -1; s <= 1; s += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                LepGeo.beam(t, s * xa, BASE_DECK_TOP, sz * zc, s * xa, top, sz * zc, 0.10D);
                LepGeo.beam(t, s * xb, BASE_DECK_TOP, sz * zc, s * xb, top, sz * zc, 0.10D);
                LepGeo.beam(t, s * xa, top, sz * zc, s * xb, top, sz * zc, 0.09D);
            }
            LepGeo.beam(t, s * xa, top, -zc, s * xa, top, zc, 0.09D);
            LepGeo.beam(t, s * xb, top, -zc, s * xb, top, zc, 0.09D);
        }
    }

    private static void ladder(Tessellator t) {
        final double xl = SCAF_HW - SCAF_WALL - 0.06D, hw = 0.17D, top = BASE_BLOCKS;
        for (int sg = -1; sg <= 1; sg += 2) {
            LepGeo.beam(t, xl, BASE_DECK_TOP, sg * hw, xl, top, sg * hw, 0.05D);
        }
        for (double y = BASE_DECK_TOP + 0.14D; y < top; y += 0.34D) {
            LepGeo.beam(t, xl, y, -hw, xl, y, hw, 0.035D);
        }
        for (int k = 0; k < BASE_BLOCKS; k++) {
            double y = k + 0.5D;
            for (int sg = -1; sg <= 1; sg += 2) {
                LepGeo.beam(t, xl, y, sg * hw, SCAF_HW, y, sg * hw, 0.035D);
            }
        }
    }

    private static void plates(Tessellator t) {
        double cxs = (PLATE_X0 + PLATE_X1) * 0.5D, hxs = (PLATE_X1 - PLATE_X0) * 0.5D;
        double czb = (BACK_Z0 + BACK_Z1) * 0.5D, hzb = (BACK_Z1 - BACK_Z0) * 0.5D;
        for (int i = 0; i < BASE_PLATES; i++) {
            double y = plateY(i), hy = BASE_PLATE_T * 0.5D;
            for (int s = -1; s <= 1; s += 2) {
                LepGeo.boxTiled(t, s * cxs, y, 0.0D, hxs, hy, PLATE_Z, 1.0D);
            }
            LepGeo.boxTiled(t, 0.0D, y, czb, BACK_X, hy, hzb, 1.0D);
        }
    }
}
