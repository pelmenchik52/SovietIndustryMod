package com.sovietindustry.models;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.render.LepGeo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** 3D model of the 110 kV substation. */
@SideOnly(Side.CLIENT)
public class ModelSubstation110kV {
    private static final int CONCRETE = 0;
    private static final int TANK = 1;
    private static final int STEEL = 2;
    private static final int PORCELAIN = 3;
    private static final int CABINET = 4;
    private static final int PORT = 5;
    private static final int PARTS = 6;

    private static final String[] TEXTURE_NAMES = {
        "substation_concrete", "substation_tank", "substation_steel",
        "substation_porcelain", "substation_cabinet", "substation_cable_port"
    };
    private static ResourceLocation[] textures;

    private static final double SLAB_H = 0.25D;

    private static final double[] HV_X = { -0.75D, -0.25D, 0.25D, 0.75D };
    private static final double HV_TOP_Y = 3.75D;
    private static final double HV_TOP_Z = -0.70D;

    private final int[] lists = new int[PARTS];
    private boolean built = false;

    private static ResourceLocation tex(int part) {
        if (textures == null) {
            textures = new ResourceLocation[PARTS];
            for (int i = 0; i < PARTS; i++) {
                textures[i] = new ResourceLocation(SovietIndustryMod.MODID, "textures/models/" + TEXTURE_NAMES[i] + ".png");
            }
        }
        return textures[part];
    }

    public void renderAll() {
        if (!built) {
            for (int part = 0; part < PARTS; part++) {
                lists[part] = GLAllocation.generateDisplayLists(1);
                GL11.glNewList(lists[part], GL11.GL_COMPILE);
                build(part);
                GL11.glEndList();
            }
            built = true;
        }
        for (int part = 0; part < PARTS; part++) {
            Minecraft.getMinecraft().renderEngine.bindTexture(tex(part));
            GL11.glCallList(lists[part]);
        }
    }

    private void build(int part) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        switch (part) {
            case CONCRETE: concrete(t); break;
            case TANK: tank(t); break;
            case STEEL: steel(t); break;
            case PORCELAIN: porcelain(t); break;
            case CABINET: cabinets(t); break;
            case PORT: ports(t); break;
            default: break;
        }
        t.draw();
    }

    private static void concrete(Tessellator t) {
        LepGeo.boxTiled(t, 0.0D, SLAB_H * 0.5D, 0.0D, 2.5D, SLAB_H * 0.5D, 2.5D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, SLAB_H + 0.04D, -2.30D, 2.30D, 0.04D, 0.12D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, SLAB_H + 0.04D,  2.30D, 2.30D, 0.04D, 0.12D, 0.5D);
        LepGeo.boxTiled(t, 0.0D, SLAB_H + 0.05D, 0.0D, 1.30D, 0.05D, 1.10D, 0.5D);
        LepGeo.boxTiled(t, -2.05D, SLAB_H + 0.05D, -1.95D, 0.30D, 0.05D, 0.30D, 0.5D);
        LepGeo.boxTiled(t,  2.05D, SLAB_H + 0.05D, -1.95D, 0.30D, 0.05D, 0.30D, 0.5D);
        LepGeo.boxTiled(t, -1.85D, SLAB_H + 0.05D,  2.15D, 0.30D, 0.05D, 0.30D, 0.5D);
        LepGeo.boxTiled(t,  1.85D, SLAB_H + 0.05D,  2.15D, 0.30D, 0.05D, 0.30D, 0.5D);
        for (int i = -1; i <= 1; i++) {
            LepGeo.boxTiled(t, i * 1.55D, SLAB_H + 0.10D, 1.55D, 0.22D, 0.10D, 0.22D, 0.5D);
        }
    }

    private static void tank(Tessellator t) {
        double by = SLAB_H + 0.10D;
        LepGeo.box(t, 0.0D, by + 1.00D, 0.0D, 1.05D, 1.00D, 0.78D);
        LepGeo.box(t, 0.0D, by + 2.10D, 0.0D, 1.12D, 0.08D, 0.85D);
        LepGeo.box(t, 0.0D, 3.05D, 0.0D, 0.85D, 0.24D, 0.24D);
        LepGeo.box(t, -0.55D, 2.72D, 0.0D, 0.07D, 0.34D, 0.07D);
        LepGeo.box(t,  0.55D, 2.72D, 0.0D, 0.07D, 0.34D, 0.07D);
        for (int i = -3; i <= 3; i++) {
            double rx = i * 0.26D;
            LepGeo.box(t, rx, by + 1.00D, -0.95D, 0.06D, 0.85D, 0.16D);
            LepGeo.box(t, rx, by + 1.00D,  0.95D, 0.06D, 0.85D, 0.16D);
        }
        LepGeo.box(t, 0.0D, by + 1.88D, -0.95D, 0.85D, 0.05D, 0.09D);
        LepGeo.box(t, 0.0D, by + 0.14D, -0.95D, 0.85D, 0.05D, 0.09D);
        LepGeo.box(t, 0.0D, by + 1.88D,  0.95D, 0.85D, 0.05D, 0.09D);
        LepGeo.box(t, 0.0D, by + 0.14D,  0.95D, 0.85D, 0.05D, 0.09D);
    }

    private static void steel(Tessellator t) {
        latticeColumn(t, -2.05D, -1.95D, 6.65D);
        latticeColumn(t,  2.05D, -1.95D, 6.65D);
        for (double y : new double[] { 6.55D, 5.55D }) {
            LepGeo.beam(t, -2.15D, y, -1.95D, 2.15D, y, -1.95D, 0.11D);
            LepGeo.beam(t, -2.15D, y - 0.38D, -1.95D, 2.15D, y - 0.38D, -1.95D, 0.07D);
            for (int j = -4; j < 4; j++) {
                boolean up = (j & 1) == 0;
                LepGeo.beam(t, j * 0.50D, up ? y - 0.38D : y, -1.95D, (j + 1) * 0.50D, up ? y : y - 0.38D, -1.95D, 0.045D);
            }
        }
        LepGeo.beam(t, -2.05D, 5.55D, -1.95D, -1.70D, 6.55D, -1.95D, 0.05D);
        LepGeo.beam(t,  2.05D, 5.55D, -1.95D,  1.70D, 6.55D, -1.95D, 0.05D);

        latticeColumn(t, -1.85D, 2.15D, 4.75D);
        latticeColumn(t,  1.85D, 2.15D, 4.75D);
        LepGeo.beam(t, -1.95D, 4.65D, 2.15D, 1.95D, 4.65D, 2.15D, 0.10D);
        LepGeo.beam(t, -1.95D, 4.30D, 2.15D, 1.95D, 4.30D, 2.15D, 0.07D);
        for (int j = -4; j < 4; j++) {
            boolean up = (j & 1) == 0;
            LepGeo.beam(t, j * 0.49D, up ? 4.30D : 4.65D, 2.15D, (j + 1) * 0.49D, up ? 4.65D : 4.30D, 2.15D, 0.045D);
        }

        for (int i = -1; i <= 1; i++) {
            double px = i * 1.55D;
            LepGeo.box(t, px, 1.15D, 1.55D, 0.09D, 0.85D, 0.09D);
            LepGeo.beam(t, px - 0.35D, 3.00D, 1.55D, px + 0.30D, 3.18D, 1.55D, 0.05D);
            LepGeo.beam(t, i * 0.85D, 3.55D, 0.85D, px, 2.95D, 1.55D, 0.05D);
            LepGeo.beam(t, px, 2.95D, 1.55D, px, 4.45D, 2.15D, 0.05D);
        }

        for (int s = -1; s <= 1; s += 2) {
            double cx = s * 2.22D;
            LepGeo.beam(t, cx, SLAB_H + 0.70D, 0.0D, cx, 1.65D, 0.0D, 0.06D);
            LepGeo.beam(t, cx, 1.65D, 0.0D, s * 1.05D, 1.65D, 0.0D, 0.06D);
        }

        double[][] hvMounts = { { -1.70D, 6.40D }, { -1.70D, 5.40D }, { 1.70D, 5.40D }, { 1.70D, 6.40D } };
        for (int i = 0; i < 4; i++) {
            cable(t, hvMounts[i][0], hvMounts[i][1], -1.95D,
                HV_X[i] * 1.15D, HV_TOP_Y, HV_TOP_Z, 0.35D);
        }
    }

    private static void cable(Tessellator t, double x1, double y1, double z1,
                              double x2, double y2, double z2, double sag) {
        int n = 8;
        double px = x1, py = y1, pz = z1;
        for (int i = 1; i <= n; i++) {
            double f = (double) i / n;
            double cx = x1 + (x2 - x1) * f;
            double cy = y1 + (y2 - y1) * f - sag * 4.0D * f * (1.0D - f);
            double cz = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, cx, cy, cz, 0.035D);
            px = cx; py = cy; pz = cz;
        }
    }

    private static void porcelain(Tessellator t) {
        double lid = SLAB_H + 0.10D + 2.18D;
        for (int i = -1; i <= 1; i++) {
            double ix = i * 0.65D;
            LepGeo.beam(t, ix, lid, 0.45D, ix * 1.3D, 3.55D, 0.85D, 0.16D);
        }
        for (double hx : HV_X) {
            LepGeo.beam(t, hx, lid, -0.60D, hx * 1.15D, HV_TOP_Y, HV_TOP_Z, 0.17D);
        }
        for (int i = -1; i <= 1; i++) {
            double px = i * 1.55D;
            LepGeo.beam(t, px, 2.00D, 1.55D, px, 2.95D, 1.55D, 0.18D);
        }
    }

    private static void cabinets(Tessellator t) {
        LepGeo.box(t, -2.22D, SLAB_H + 0.35D, 0.0D, 0.24D, 0.35D, 0.45D);
        LepGeo.box(t,  2.22D, SLAB_H + 0.35D, 0.0D, 0.24D, 0.35D, 0.45D);
    }

    private static void ports(Tessellator t) {
        LepGeo.padX(t,  2.503D, SLAB_H * 0.5D, 0.0D, 0.125D, true);
        LepGeo.padX(t, -2.503D, SLAB_H * 0.5D, 0.0D, 0.125D, false);
    }

    private static void latticeColumn(Tessellator t, double cx, double cz, double h) {
        double hw = 0.18D;
        int steps = (int) Math.round(h);
        double dh = h / steps;
        for (int s = 0; s < steps; s++) {
            double y0 = SLAB_H + s * dh;
            double y1 = SLAB_H + (s + 1) * dh;
            LepGeo.beam(t, cx - hw, y0, cz - hw, cx - hw, y1, cz - hw, 0.06D);
            LepGeo.beam(t, cx + hw, y0, cz - hw, cx + hw, y1, cz - hw, 0.06D);
            LepGeo.beam(t, cx + hw, y0, cz + hw, cx + hw, y1, cz + hw, 0.06D);
            LepGeo.beam(t, cx - hw, y0, cz + hw, cx - hw, y1, cz + hw, 0.06D);
            LepGeo.beam(t, cx - hw, y0, cz - hw, cx + hw, y1, cz - hw, 0.04D);
            LepGeo.beam(t, cx - hw, y0, cz + hw, cx + hw, y1, cz + hw, 0.04D);
            LepGeo.beam(t, cx - hw, y0, cz - hw, cx - hw, y1, cz + hw, 0.04D);
            LepGeo.beam(t, cx + hw, y0, cz - hw, cx + hw, y1, cz + hw, 0.04D);
        }
    }
}
