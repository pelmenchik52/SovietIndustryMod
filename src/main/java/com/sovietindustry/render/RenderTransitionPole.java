package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.CatenaryAim;
import com.sovietindustry.tileentities.TileEntityContactMast;
import com.sovietindustry.tileentities.TileEntityTransitionPole;
import com.sovietindustry.tileentities.TileEntityTransitionTop;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Contact mast with the disconnector and the feeder crossarm above it. */
@SideOnly(Side.CLIENT)
public class RenderTransitionPole extends TileEntitySpecialRenderer {
    private static final ResourceLocation[] TEXTURES = {
        texture("lep_steel"), texture("substation_porcelain"), texture("traction_copper"),
        texture("traction_sign"), texture("traction_porcelain")
    };

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(SovietIndustryMod.MODID, "textures/models/" + name + ".png");
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityTransitionPole p = (TileEntityTransitionPole) te;
        if (p.isSynced()) {
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef(-p.angle, 0.0F, 1.0F, 0.0F);
            TileEntityTransitionTop top = p.getTop();
            draw(p.mastHeight, p.wireHeight, p.wireOffset, p.isClosed(),
                top == null ? new boolean[] { true, false } : top.usedSides());
            AimOutline.draw(CatenaryAim.armBox(p.wireHeight, p.wireOffset), 0.0D);
            if (top != null) AimOutline.draw(CatenaryAim.topBox(), top.yCoord - p.yCoord);
            GL11.glPopMatrix();
        }
        LepWireRenderer.render(p, x, y, z);
    }

    static void draw(double h, double w, double off, boolean closed, boolean[] sides) {
        Minecraft.getMinecraft().renderEngine.bindTexture(RenderContactMast.TEXTURE);
        RenderContactMast.draw(h, w, off, true);
        GL11.glDisable(GL11.GL_CULL_FACE);
        // the concrete pole goes on up to the feeder crossarm
        Tessellator t = Tessellator.instance;
        List<Object> key = DisplayLists.key("transitionPole", h);
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            extension(t, h);
            t.draw();
            DisplayLists.end(key);
        }
        for (int part = 0; part < TEXTURES.length; part++) {
            Minecraft.getMinecraft().renderEngine.bindTexture(TEXTURES[part]);
            key = DisplayLists.key("transitionPart", part, h, closed, sides[0], sides[1]);
            if (DisplayLists.call(key)) continue;
            DisplayLists.begin(key);
            t.startDrawingQuads();
            if (part == 0) steel(t, h, closed, sides);
            else if (part == 1) insulators(t, h);
            else if (part == 2) blades(t, h, closed);
            else if (part == 3) sign(t);
            else strings(t, h, sides);
            t.draw();
            DisplayLists.end(key);
        }
        // the jumpers are plain dark conductors, the same colour as the line wires
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(0.16F, 0.17F, 0.18F, 1.0F);
        key = DisplayLists.key("transitionJumpers", h, w, off, sides[0], sides[1]);
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            jumpers(t, h, w, off, sides);
            t.draw();
            DisplayLists.end(key);
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** The two disconnectors stand beside the pole, at local Z = -0.42 and +0.42. */
    private static final double SW_Z = 0.42D;
    /** Local X of the insulators: the frame reaches over the cantilever, to -X. */
    private static final double IN_X = -0.48D;
    private static final double OUT_X = -1.38D;
    /** Heights above the mast: the frame clears the cantilever, the crossarm clears the open blades. */
    private static final double DECK = 1.6D;
    private static final double ARM = TileEntityTransitionPole.TOP_ABOVE + TileEntityTransitionTop.PAIR_Y;
    private static final double PZ = TileEntityTransitionTop.PAIR_Z;
    private static final double SX = TileEntityTransitionTop.STRING_X;

    private static void extension(Tessellator t, double h) {
        RenderContactMast.beam(t, 0, h, 0, h + ARM + 0.15D, 0.27D, RenderContactMast.CONCRETE, h);
    }

    private static void steel(Tessellator t, double h, boolean closed, boolean[] sides) {
        double deck = h + DECK;
        double foot = h + 0.65D;
        LepGeo.beam(t, 0, h + ARM, -0.85D, 0, h + ARM, 0.85D, 0.11D);
        // clamps around the pole
        for (double y : new double[] { foot, deck, h + ARM }) {
            LepGeo.box(t, 0, y, 0, 0.19D, 0.06D, 0.19D);
        }
        // metal ends of the horizontal strings
        for (int s = 0; s < 2; s++) {
            if (!sides[s]) continue;
            double d = s == 0 ? -1 : 1;
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, 0, h + ARM, k * PZ, d * 0.16D, h + ARM, k * PZ, 0.05D);
                LepGeo.beam(t, d * (SX - 0.1D), h + ARM, k * PZ, d * SX, h + ARM, k * PZ, 0.07D);
            }
        }
        // cantilevered frame on the side of the pole
        for (int k = -1; k <= 1; k += 2) {
            LepGeo.beam(t, 0.2D, deck, k * SW_Z, OUT_X - 0.22D, deck, k * SW_Z, 0.11D);
            LepGeo.beam(t, 0.2D, deck - 0.13D, k * SW_Z, OUT_X - 0.22D, deck - 0.13D, k * SW_Z, 0.05D);
            LepGeo.beam(t, -0.12D, foot, k * 0.14D, OUT_X, deck - 0.14D, k * SW_Z, 0.07D);
            LepGeo.beam(t, -0.12D, foot, k * 0.14D, IN_X, deck - 0.14D, k * SW_Z, 0.05D);
        }
        for (double x : new double[] { 0.2D, IN_X, (IN_X + OUT_X) / 2.0D, OUT_X, OUT_X - 0.22D }) {
            LepGeo.beam(t, x, deck - 0.04D, -SW_Z - 0.05D, x, deck - 0.04D, SW_Z + 0.05D, 0.07D);
        }
        for (int k = -1; k <= 1; k += 2) {
            double z = k * SW_Z;
            // flanges under and metal caps over every insulator
            for (double x : new double[] { IN_X, OUT_X }) {
                LepGeo.box(t, x, deck + 0.09D, z, 0.11D, 0.035D, 0.11D);
                LepGeo.box(t, x, deck + 0.82D, z, 0.09D, 0.07D, 0.09D);
                LepGeo.beam(t, x, deck + 0.85D, z, x, deck + 0.99D, z, 0.07D);
            }
            // the lever that carries the blade, with its counterweight end
            double lean = closed ? -0.16D : 0.2D;
            LepGeo.beam(t, OUT_X, deck + 0.95D, z, OUT_X + lean, deck + 1.33D, z, 0.075D);
            LepGeo.box(t, OUT_X + lean, deck + 1.35D, z, 0.05D, 0.05D, 0.05D);
            // crank under the deck
            LepGeo.beam(t, OUT_X, deck - 0.04D, z, OUT_X + 0.16D, deck - 0.3D, z, 0.05D);
        }
        // common shaft, then the drive rod back to the pole and down to the cabinet
        LepGeo.beam(t, OUT_X + 0.16D, deck - 0.3D, -SW_Z - 0.1D, OUT_X + 0.16D, deck - 0.3D, SW_Z + 0.1D, 0.055D);
        LepGeo.beam(t, OUT_X + 0.16D, deck - 0.3D, SW_Z + 0.1D, 0.3D, h - 0.3D, 0.34D, 0.045D);
        LepGeo.beam(t, 0.3D, h - 0.3D, 0.34D, 0.08D, 1.85D, 0.32D, 0.05D);
        // drive cabinet bolted flat to the pole, with two clamps around it
        LepGeo.box(t, 0.0D, 1.45D, 0.31D, 0.28D, 0.45D, 0.15D);
        for (double y : new double[] { 1.15D, 1.75D }) {
            LepGeo.box(t, 0, y, 0, 0.2D, 0.05D, 0.2D);
        }
        // earthing strap and the impedance bond beside the rail
        LepGeo.beam(t, 0.0D, 1.0D, 0.31D, 0.0D, 0.05D, 0.3D, 0.035D);
        LepGeo.box(t, -0.95D, 0.16D, 0.55D, 0.3D, 0.16D, 0.22D);
        LepGeo.beam(t, -0.65D, 0.12D, 0.55D, 0.0D, 0.12D, 0.3D, 0.05D);
        double handle = closed ? 1.0D : 1.7D;
        LepGeo.beam(t, 0.28D, 1.45D, 0.35D, 0.6D, handle + 0.1D, 0.4D, 0.06D);
    }

    /** Post insulators of the disconnectors. */
    private static void insulators(Tessellator t, double h) {
        for (int k = -1; k <= 1; k += 2) {
            disc(t, IN_X, h + DECK + 0.07D, k * SW_Z, h + DECK + 0.75D, 0.14D, 5);
            disc(t, OUT_X, h + DECK + 0.07D, k * SW_Z, h + DECK + 0.75D, 0.14D, 5);
        }
    }

    /** Tension strings lying sideways, towards the span they hold. */
    private static void strings(Tessellator t, double h, boolean[] sides) {
        double y = h + ARM;
        for (int s = 0; s < 2; s++) {
            if (!sides[s]) continue;
            double d = s == 0 ? -1 : 1;
            for (int k = -1; k <= 1; k += 2) {
                LepGeo.beam(t, d * 0.16D, y, k * PZ, d * (SX - 0.1D), y, k * PZ, 0.05D);
                for (int i = 0; i < 3; i++) {
                    double x = d * (0.23D + i * 0.13D);
                    LepGeo.box(t, x, y, k * PZ, 0.035D, 0.13D, 0.08D);
                    LepGeo.box(t, x, y, k * PZ, 0.035D, 0.08D, 0.13D);
                }
            }
        }
    }

    private static void blades(Tessellator t, double h, boolean closed) {
        double cap = h + DECK + 0.9D;
        for (int k = -1; k <= 1; k += 2) {
            double z = k * SW_Z;
            if (closed) {
                LepGeo.beam(t, OUT_X, cap, z, IN_X, cap, z, 0.075D);
            } else {
                LepGeo.beam(t, OUT_X, cap, z, OUT_X + 0.55D, cap + 0.72D, z, 0.075D);
            }
        }
    }

    /** Warning triangle on the drive cabinet, stacked from thin strips. */
    private static void sign(Tessellator t) {
        for (int i = 0; i < 5; i++) {
            LepGeo.box(t, 0.0D, 1.5D + i * 0.05D, 0.465D, 0.15D - i * 0.03D, 0.025D, 0.008D);
        }
    }

    private static void disc(Tessellator t, double x, double y0, double z, double y1, double r, int n) {
        LepGeo.beam(t, x, y0, z, x, y1, z, r);
        double step = (y1 - y0) / n;
        for (int i = 0; i < n; i++) {
            double y = y0 + (i + 0.5D) * step;
            LepGeo.box(t, x, y, z, r, step * 0.2D, r * 0.6D);
            LepGeo.box(t, x, y, z, r * 0.6D, step * 0.2D, r);
        }
    }

    private static void jumpers(Tessellator t, double h, double w, double off, boolean[] sides) {
        double cap = h + DECK + 0.9D;
        double top = h + ARM;
        double messenger = Math.min(w + 1.85D, h - 0.4D);
        for (int k = -1; k <= 1; k += 2) {
            // feeder side: from the string down to the insulators next to the pole
            if (sides[0] && sides[1]) sag(t, -SX, top, k * PZ, SX, top, k * PZ, 0.6D);
            double from = sides[0] ? -SX : SX;
            sag(t, from, top, k * PZ, IN_X, cap, k * SW_Z, 0.15D);
        }
        // line side: the outer terminals are bridged, one wire goes to the messenger cable
        LepGeo.beam(t, OUT_X, cap, -SW_Z, OUT_X, cap, SW_Z, 0.045D);
        sag(t, OUT_X, cap, 0, -off, messenger, 0, 0.3D);
        // tap from the feeder along the track, passing beside the pole
        sag(t, TileEntityContactMast.FEEDER_X, h - 0.95D, 0, 0.35D, h + 2.2D, 0.6D, 0.15D);
        sag(t, 0.35D, h + 2.2D, 0.6D, IN_X, cap, SW_Z, -0.25D);
    }

    private static void sag(Tessellator t, double x1, double y1, double z1,
                            double x2, double y2, double z2, double drop) {
        double px = x1, py = y1, pz = z1;
        for (int i = 1; i <= 8; i++) {
            double f = i / 8.0D;
            double x = x1 + (x2 - x1) * f;
            double y = y1 + (y2 - y1) * f - drop * 4.0D * f * (1.0D - f);
            double z = z1 + (z2 - z1) * f;
            LepGeo.beam(t, px, py, pz, x, y, z, 0.045D);
            px = x;
            py = y;
            pz = z;
        }
    }
}
