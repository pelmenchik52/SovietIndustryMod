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

/**
 * 3D model of the traction substation. Model X spans -7..7, Z -3.5..3.5,
 * inputs on -Z, feeder outputs on +Z.
 */
@SideOnly(Side.CLIENT)
public class ModelTractionSubstation {
    private static final String[] TEXTURE_NAMES = {
        "substation_concrete", "traction_tank", "substation_steel",
        "substation_porcelain", "traction_porcelain", "substation_cabinet", "traction_brick",
        "lep_steel"
    };
    private static final int CONCRETE = 0, TANK = 1, STEEL = 2, BROWN = 3, WHITE = 4, CABINET = 5, BRICK = 6, RUST = 7;
    private static final int PARTS = 8;
    private static final double SLAB_H = 0.25D;

    private static final double[] TRANSFORMER_X = { -3.5D, 3.5D };
    private static final double[] INPUT_X = { -3.5D, 3.5D };
    private static final double[] PHASE_X = { -1.75D, 0.0D, 1.75D };
    private static final double[] OUTPUT_X = { -5.5D, -1.5D, 1.5D, 5.5D };

    private final int[] lists = new int[PARTS];
    private boolean built = false;
    private ResourceLocation[] textures;

    public void renderAll() {
        if (!built) {
            textures = new ResourceLocation[PARTS];
            for (int part = 0; part < PARTS; part++) {
                textures[part] = new ResourceLocation(SovietIndustryMod.MODID,
                    "textures/models/" + TEXTURE_NAMES[part] + ".png");
                lists[part] = GLAllocation.generateDisplayLists(1);
                GL11.glNewList(lists[part], GL11.GL_COMPILE);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                build(t, part);
                t.draw();
                GL11.glEndList();
            }
            built = true;
        }
        for (int part = 0; part < PARTS; part++) {
            Minecraft.getMinecraft().renderEngine.bindTexture(textures[part]);
            GL11.glCallList(lists[part]);
        }
    }

    private static void build(Tessellator t, int part) {
        switch (part) {
            case CONCRETE: concrete(t); break;
            case TANK: transformers(t); break;
            case STEEL: steel(t); break;
            case BROWN: brownInsulators(t); break;
            case WHITE: whiteInsulators(t); break;
            case CABINET: cabinets(t); break;
            case BRICK: house(t); break;
            case RUST:
                for (double x : OUTPUT_X) mast(t, x, 3.0D, SLAB_H, true);
                break;
            default: break;
        }
    }

    private static void concrete(Tessellator t) {
        LepGeo.boxTiled(t, 0.0D, SLAB_H * 0.5D, 0.0D, 7.0D, SLAB_H * 0.5D, 3.5D, 0.5D);
        for (double x : TRANSFORMER_X) {
            LepGeo.boxTiled(t, x, SLAB_H + 0.08D, -0.6D, 1.45D, 0.08D, 1.05D, 0.5D);
        }
    }

    private static void transformers(Tessellator t) {
        double by = SLAB_H + 0.16D;
        for (double x : TRANSFORMER_X) {
            // tank and lid
            LepGeo.box(t, x, by + 1.10D, -0.6D, 0.95D, 1.05D, 0.60D);
            LepGeo.box(t, x, by + 2.21D, -0.6D, 1.05D, 0.07D, 0.70D);
            // radiators on both faces
            for (int i = -3; i <= 3; i++) {
                LepGeo.box(t, x + i * 0.24D, by + 1.05D, -1.37D, 0.05D, 0.85D, 0.16D);
                LepGeo.box(t, x + i * 0.24D, by + 1.05D, 0.17D, 0.05D, 0.85D, 0.16D);
            }
            // conservator drum on two brackets, drawn as crossed boxes to look round
            double cy = by + 3.05D;
            LepGeo.box(t, x, cy, -0.15D, 0.75D, 0.30D, 0.18D);
            LepGeo.box(t, x, cy, -0.15D, 0.75D, 0.18D, 0.30D);
            LepGeo.box(t, x, cy, -0.15D, 0.75D, 0.25D, 0.25D);
            LepGeo.box(t, x - 0.5D, by + 2.55D, -0.15D, 0.05D, 0.28D, 0.05D);
            LepGeo.box(t, x + 0.5D, by + 2.55D, -0.15D, 0.05D, 0.28D, 0.05D);
        }
    }

    private static void steel(Tessellator t) {
        // two 110 kV input portals
        for (double cx : INPUT_X) {
            column(t, cx - 3.2D, -3.0D, 8.6D);
            column(t, cx + 3.2D, -3.0D, 8.6D);
            truss(t, cx - 3.3D, cx + 3.3D, 7.75D, 8.15D, -3.0D);
            for (double px : PHASE_X) {
                LepGeo.beam(t, cx + px, 7.4D, -3.0D, cx + px, 7.75D, -3.0D, 0.06D);
            }
            LepGeo.beam(t, cx, 8.15D, -3.0D, cx, 9.0D, -3.0D, 0.10D);
        }
        // busbar platforms beside the transformers
        for (int s = -1; s <= 1; s += 2) {
            double px = s * 5.5D;
            for (int i = -1; i <= 1; i += 2) {
                for (int k = -1; k <= 1; k += 2) {
                    LepGeo.box(t, px + i * 0.45D, 1.35D, -0.6D + k * 0.65D, 0.05D, 1.10D, 0.05D);
                }
                LepGeo.beam(t, px + i * 0.5D, 2.45D, -1.35D, px + i * 0.5D, 2.45D, 0.15D, 0.10D);
                LepGeo.beam(t, px + i * 0.45D, 0.3D, -1.25D, px + i * 0.45D, 2.4D, 0.05D, 0.04D);
            }
            for (int k = -1; k <= 1; k++) {
                LepGeo.beam(t, px - 0.5D, 2.45D, -0.6D + k * 0.7D, px + 0.5D, 2.45D, -0.6D + k * 0.7D, 0.08D);
                // busbar from the platform to the transformer
                double bz = -0.6D + k * 0.45D;
                LepGeo.beam(t, px, 3.25D, bz, s * 4.0D, 3.55D, bz, 0.05D);
            }
        }

        // one drop per phase from the 110 kV portals to the transformer bushings
        for (int c = 0; c < 2; c++) {
            for (int i = 0; i < 3; i++) {
                double x = INPUT_X[c] + PHASE_X[i];
                double tx = TRANSFORMER_X[c] + (i - 1) * 0.6D;
                cable(t, x, 7.4D, -3.0D, tx, 4.05D, -0.95D, 0.3D);
            }
        }
        // the pair on top of each feeder mast comes down over the lower insulators to the equipment
        for (double x : OUTPUT_X) {
            boolean outer = Math.abs(x) > 3.0D;
            double fromX = Math.signum(x) * (outer ? 4.7D : 0.8D);
            double fromY = SLAB_H + (outer ? 2.08D : 2.56D);
            for (int s = -1; s <= 1; s += 2) {
                double wx = x + s * 0.65D;
                cable(t, wx, 8.42D, 3.0D, wx, 7.5D, 2.65D, 0.0D);
                cable(t, wx, 7.5D, 2.65D, wx, 6.45D, 3.0D, 0.0D);
                cable(t, wx, 6.45D, 3.0D, fromX + s * 0.2D, fromY, 1.4D, 0.25D);
            }
        }
    }

    private static void brownInsulators(Tessellator t) {
        double lid = SLAB_H + 0.16D + 2.28D;
        for (double x : TRANSFORMER_X) {
            for (int i = -1; i <= 1; i++) {
                ribbed(t, x + i * 0.6D, lid, -0.95D, 4.05D, 0.30D);
            }
        }
        for (double x : OUTPUT_X) mastInsulators(t, x, 3.0D, true);
    }

    private static void whiteInsulators(Tessellator t) {
        for (int s = -1; s <= 1; s += 2) {
            for (int k = -1; k <= 1; k++) {
                ribbed(t, s * 5.5D, 2.5D, -0.6D + k * 0.45D, 3.25D, 0.34D);
                ribbed(t, s * 3.5D + s * 0.5D, SLAB_H + 0.16D + 2.28D, -0.6D + k * 0.45D, 3.55D, 0.24D);
            }
        }
    }

    private static void cabinets(Tessellator t) {
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 4; i++) {
                double x = s * (2.9D + i * 0.9D);
                LepGeo.box(t, x, SLAB_H + 1.0D, 1.4D, 0.42D, 1.0D, 0.38D);
                LepGeo.box(t, x, SLAB_H + 2.03D, 1.4D, 0.45D, 0.05D, 0.42D);
            }
        }
    }

    private static void house(Tessellator t) {
        // rectifier building with a flat roof
        LepGeo.boxTiled(t, 0.0D, SLAB_H + 1.20D, 0.0D, 1.0D, 1.20D, 1.45D, 1.0D);
        LepGeo.boxTiled(t, 0.0D, SLAB_H + 2.48D, 0.0D, 1.12D, 0.08D, 1.55D, 1.0D);
    }

    /** Lattice feeder mast; the pair of wires leaves from the top crossarm only. */
    static void mast(Tessellator t, double x, double z, double y0, boolean lowerArm) {
        double top = 8.6D;
        for (int i = -1; i <= 1; i += 2) {
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, x + i * 0.34D, y0, z + k * 0.34D, x + i * 0.14D, top, z + k * 0.14D, 0.07D);
            }
        }
        int n = 14;
        for (int s = 0; s < n; s++) {
            double ya = y0 + (top - y0) * s / n;
            double yb = y0 + (top - y0) * (s + 1) / n;
            double wa = 0.34D - 0.20D * s / n;
            double wb = 0.34D - 0.20D * (s + 1) / n;
            int d = (s & 1) == 0 ? 1 : -1;
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, x - d * wa, ya, z + k * wa, x + d * wb, yb, z + k * wb, 0.035D);
                LepGeo.beam(t, x + k * wa, ya, z - d * wa, x + k * wb, yb, z + d * wb, 0.035D);
            }
        }
        LepGeo.beam(t, x - 0.80D, 8.0D, z, x + 0.80D, 8.0D, z, 0.10D);
        if (lowerArm) LepGeo.beam(t, x - 0.85D, 6.0D, z, x + 0.85D, 6.0D, z, 0.10D);
    }

    static void mastInsulators(Tessellator t, double x, double z, boolean lowerArm) {
        for (int s = -1; s <= 1; s += 2) {
            ribbed(t, x + s * 0.65D, 8.0D, z, 8.42D, 0.26D);
            if (lowerArm) ribbed(t, x + s * 0.65D, 6.05D, z, 6.45D, 0.24D);
        }
    }

    private static void ribbed(Tessellator t, double x, double y0, double z, double y1, double width) {
        LepGeo.beam(t, x, y0, z, x, y1, z, width * 0.45D);
        int discs = (int) Math.max(3, Math.floor((y1 - y0) / 0.18D));
        double step = (y1 - y0) / discs;
        for (int i = 0; i < discs; i++) {
            LepGeo.box(t, x, y0 + (i + 0.5D) * step, z, width * 0.5D, step * 0.22D, width * 0.5D);
        }
    }

    private static void column(Tessellator t, double x, double z, double top) {
        double hw = 0.17D;
        for (int i = -1; i <= 1; i += 2) {
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, x + i * hw, SLAB_H, z + k * hw, x + i * hw, top, z + k * hw, 0.06D);
            }
        }
        boolean up = true;
        for (double y = SLAB_H; y + 0.5D <= top; y += 0.5D) {
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, x - hw, up ? y : y + 0.5D, z + k * hw, x + hw, up ? y + 0.5D : y, z + k * hw, 0.035D);
                LepGeo.beam(t, x + k * hw, up ? y : y + 0.5D, z - hw, x + k * hw, up ? y + 0.5D : y, z + hw, 0.035D);
            }
            up = !up;
        }
    }

    private static void truss(Tessellator t, double x1, double x2, double y0, double y1, double z) {
        LepGeo.beam(t, x1, y0, z, x2, y0, z, 0.10D);
        LepGeo.beam(t, x1, y1, z, x2, y1, z, 0.10D);
        int n = (int) Math.ceil((x2 - x1) / 0.5D);
        double step = (x2 - x1) / n;
        for (int i = 0; i < n; i++) {
            boolean up = (i & 1) == 0;
            LepGeo.beam(t, x1 + i * step, up ? y0 : y1, z, x1 + (i + 1) * step, up ? y1 : y0, z, 0.045D);
        }
    }

    private static void cable(Tessellator t, double x1, double y1, double z1,
                              double x2, double y2, double z2, double sag) {
        double px = x1, py = y1, pz = z1;
        for (int i = 1; i <= 8; i++) {
            double f = i / 8.0D;
            double cx = x1 + (x2 - x1) * f;
            double cy = y1 + (y2 - y1) * f - sag * 4.0D * f * (1.0D - f);
            double cz = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, cx, cy, cz, 0.035D);
            px = cx;
            py = cy;
            pz = cz;
        }
    }
}
