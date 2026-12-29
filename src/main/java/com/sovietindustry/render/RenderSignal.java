package com.sovietindustry.render;

import static com.sovietindustry.render.RenderBarrier.bar;
import static com.sovietindustry.render.RenderBarrier.box;
import static com.sovietindustry.render.RenderBarrier.disc;
import static com.sovietindustry.render.RenderBarrier.face;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.tileentities.TileEntitySignal;
import com.sovietindustry.tileentities.TileEntitySignalDwarf;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

/** Draws both railway signals with 32-sided round parts. Lamps face local +Z. */
@SideOnly(Side.CLIENT)
public class RenderSignal extends TileEntitySpecialRenderer {
    static final ResourceLocation TEXTURE =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/signal.png");
    private static final int SIDES = 32;

    // texture areas: u0, v0, u1, v1
    private static final double[] METAL = { 1, 1, 31, 31 };
    private static final double[] DARK = { 33, 1, 63, 31 };
    private static final double[] HOOD = { 65, 1, 95, 31 };
    private static final double[] WHITE = { 97, 1, 127, 31 };
    private static final double[] GREEN_OFF = { 129, 1, 159, 31 };
    private static final double[] GREEN_ON = { 161, 1, 191, 31 };
    private static final double[] RED_OFF = { 193, 1, 223, 31 };
    private static final double[] RED_ON = { 225, 1, 255, 31 };
    private static final double[] YELLOW_OFF = { 1, 33, 31, 63 };
    private static final double[] YELLOW_ON = { 33, 33, 63, 63 };
    private static final double[] BLUE_OFF = { 65, 33, 95, 63 };
    private static final double[] BLUE_ON = { 97, 33, 127, 63 };
    private static final double[] MOON_OFF = { 129, 33, 159, 63 };
    private static final double[] MOON_ON = { 161, 33, 191, 63 };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntitySignal s = (TileEntitySignal) te;
        boolean dwarf = s instanceof TileEntitySignalDwarf;
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-s.angle, 0.0F, 1.0F, 0.0F);
        draw(dwarf);
        drawLenses(dwarf, s.power);
        drawLabel(dwarf, s.label);
        GL11.glPopMatrix();
    }

    /** Everything except the lenses and the plate text. */
    static void draw(boolean dwarf) {
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        if (dwarf) {
            box(t, -0.16D, 0.16D, 0, 0.06D, -0.16D, 0.16D, METAL);
            tube(t, 0, 0.06D, 0, 0, 0.55D, 0, 0.07D, SIDES, DARK);
            tube(t, 0, 0.55D, 0, 0, 0.62D, 0, 0.11D, SIDES, METAL);
            head(t, 0.99D, 0.78D, 0.22D, -0.14D, 0.08D);
            hood(t, 1.17D, 0.15D, 0.08D, 0.2D);
            hood(t, 0.81D, 0.15D, 0.08D, 0.2D);
            for (int i = -1; i <= 1; i++) {
                box(t, i * 0.21D - 0.1D, i * 0.21D + 0.1D, 0.17D, 0.47D, 0.07D, 0.11D, WHITE);
            }
        } else {
            tube(t, 0, 0, 0, 0, 0.9D, 0, 0.14D, SIDES, DARK);
            tube(t, 0, 0.9D, 0, 0, 6.4D, 0, 0.12D, SIDES, METAL);
            double[] rings = { 0.9D, 3.2D, 5.0D };
            for (double ry : rings) {
                tube(t, 0, ry, 0, 0, ry + 0.08D, 0, 0.15D, SIDES, METAL);
            }
            box(t, -0.42D, -0.13D, 0.55D, 1.05D, -0.12D, 0.14D, METAL);

            head(t, 5.75D, 1.55D, 0.34D, 0.18D, 0.34D);
            for (int i = -1; i <= 1; i++) {
                hood(t, 5.75D + i * 0.44D, 0.23D, 0.34D, 0.55D);
            }
            box(t, -0.06D, 0.06D, 5.3D, 5.38D, 0, 0.18D, METAL);
            box(t, -0.06D, 0.06D, 6.2D, 6.28D, 0, 0.18D, METAL);

            // number plates
            box(t, -0.14D, 0.14D, 4.26D, 4.58D, 0.11D, 0.17D, DARK);
            box(t, -0.14D, 0.14D, 3.92D, 4.24D, 0.11D, 0.17D, DARK);

            // ladder behind the mast
            for (int i = -1; i <= 1; i += 2) {
                tube(t, i * 0.17D, 0, -0.95D, i * 0.17D, 5.4D, -0.28D, 0.028D, 8, METAL);
            }
            for (int i = 1; i <= 20; i++) {
                double k = i / 21.0D, ly = 5.4D * k, lz = -0.95D + 0.67D * k;
                tube(t, -0.17D, ly, lz, 0.17D, ly, lz, 0.017D, 6, METAL);
            }
            for (int i = 1; i < rings.length; i++) {
                double ry = rings[i] + 0.04D, lz = -0.95D + 0.67D * ry / 5.4D;
                tube(t, 0, ry, 0, 0, ry, lz, 0.025D, 8, METAL);
                tube(t, -0.17D, ry, lz, 0.17D, ry, lz, 0.025D, 8, METAL);
            }
        }
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** The lit lens ignores world light so that it glows at night. */
    static void drawLenses(boolean dwarf, int power) {
        boolean powered = power > 0;
        if (dwarf) {
            lens(1.17D, 0.115D, 0.08D, powered ? MOON_ON : MOON_OFF, powered);
            lens(0.81D, 0.115D, 0.08D, powered ? BLUE_OFF : BLUE_ON, !powered);
        } else {
            // top to bottom: red, yellow, green
            boolean amber = powered && power < 8, green = power >= 8;
            lens(6.19D, 0.175D, 0.34D, powered ? RED_OFF : RED_ON, !powered);
            lens(5.75D, 0.175D, 0.34D, amber ? YELLOW_ON : YELLOW_OFF, amber);
            lens(5.31D, 0.175D, 0.34D, green ? GREEN_ON : GREEN_OFF, green);
        }
    }

    private static void lens(double y, double r, double z, double[] uv, boolean on) {
        Tessellator t = Tessellator.instance;
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        GL11.glDisable(GL11.GL_CULL_FACE);
        if (on) {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        }
        t.startDrawingQuads();
        disc(t, 0, y, r, z, z + 0.015D, uv);
        t.draw();
        if (on) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void drawLabel(boolean dwarf, String label) {
        if (label.isEmpty()) {
            label = dwarf ? "\u041c74" : "\u04275";
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        // the dwarf has three boards side by side, the mast two boards one above another
        int boards = dwarf ? 3 : 2;
        for (int i = 0; i < boards && i < label.length(); i++) {
            // the last board takes the rest of the text
            String text = i == boards - 1 ? label.substring(i) : label.substring(i, i + 1);
            double px = dwarf ? (i - 1) * 0.21D : 0;
            double py = dwarf ? 0.32D : 4.42D - i * 0.34D;
            double pz = dwarf ? 0.115D : 0.175D;
            double width = dwarf ? 0.18D : 0.24D;
            double scale = Math.min(0.025D, width / Math.max(1, font.getStringWidth(text)));
            GL11.glPushMatrix();
            GL11.glTranslated(px, py, pz);
            GL11.glScaled(scale, -scale, scale);
            GL11.glNormal3f(0.0F, 0.0F, -1.0F);
            font.drawString(text, -font.getStringWidth(text) / 2, -4, dwarf ? 0x141414 : 0xE4E4DC);
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Rounded lamp head, z0..z1 deep. */
    private static void head(Tessellator t, double cy, double h, double r, double z0, double z1) {
        double s = h * 0.5D - r;
        disc(t, 0, cy + s, r, z0, z1, DARK);
        disc(t, 0, cy - s, r, z0, z1, DARK);
        box(t, -r, r, cy - s, cy + s, z0, z1, DARK);
    }

    /** A long visor over a lens, longest at the top. */
    private static void hood(Tessellator t, double cy, double r, double z, double length) {
        double step = Math.PI * 2.0D / SIDES;
        for (int i = -1; i < SIDES / 2 + 1; i++) {
            double a0 = step * i, a1 = a0 + step;
            double[] p = { Math.cos(a0) * r, cy + Math.sin(a0) * r };
            double[] q = { Math.cos(a1) * r, cy + Math.sin(a1) * r };
            double e0 = z + length * (0.45D + 0.55D * Math.max(0.0D, Math.sin(a0)));
            double e1 = z + length * (0.45D + 0.55D * Math.max(0.0D, Math.sin(a1)));
            face(t, p, z, q, z, q, e1, p, e0, HOOD, Math.cos(a0), Math.sin(a0), 0);
        }
    }

    /** A round rod between two points, with closed ends. */
    private static void tube(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1,
                             double r, int sides, double[] uv) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= len;
        dy /= len;
        dz /= len;
        // two unit vectors across the rod
        double ux, uy, uz;
        if (Math.abs(dz) < 0.9D) {
            double n = Math.sqrt(dx * dx + dy * dy);
            ux = dy / n;
            uy = -dx / n;
            uz = 0;
        } else {
            double n = Math.sqrt(dx * dx + dz * dz);
            ux = -dz / n;
            uy = 0;
            uz = dx / n;
        }
        double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        double u = (uv[0] + uv[2]) / 1024.0D, v = (uv[1] + uv[3]) / 1024.0D;
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2.0D * i / sides, b = Math.PI * 2.0D * (i + 1) / sides;
            double ax = r * (Math.cos(a) * ux + Math.sin(a) * wx), ay = r * (Math.cos(a) * uy + Math.sin(a) * wy);
            double az = r * (Math.cos(a) * uz + Math.sin(a) * wz);
            double bx = r * (Math.cos(b) * ux + Math.sin(b) * wx), by = r * (Math.cos(b) * uy + Math.sin(b) * wy);
            double bz = r * (Math.cos(b) * uz + Math.sin(b) * wz);
            t.setNormal((float) (ax / r), (float) (ay / r), (float) (az / r));
            t.addVertexWithUV(x0 + ax, y0 + ay, z0 + az, u, v);
            t.addVertexWithUV(x0 + bx, y0 + by, z0 + bz, u, v);
            t.addVertexWithUV(x1 + bx, y1 + by, z1 + bz, u, v);
            t.addVertexWithUV(x1 + ax, y1 + ay, z1 + az, u, v);
            for (int k = 0; k < 2; k++) {
                double cx = k == 0 ? x0 : x1, cy = k == 0 ? y0 : y1, cz = k == 0 ? z0 : z1;
                double s = k == 0 ? -1.0D : 1.0D;
                t.setNormal((float) (s * dx), (float) (s * dy), (float) (s * dz));
                t.addVertexWithUV(cx, cy, cz, u, v);
                t.addVertexWithUV(cx + ax, cy + ay, cz + az, u, v);
                t.addVertexWithUV(cx + bx, cy + by, cz + bz, u, v);
                t.addVertexWithUV(cx + bx, cy + by, cz + bz, u, v);
            }
        }
    }
}
