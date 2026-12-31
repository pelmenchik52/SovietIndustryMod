package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.blocks.BlockCatenaryTruss;
import com.sovietindustry.blocks.ModBlocks;
import com.sovietindustry.tileentities.TileEntityCatenaryArm;
import com.sovietindustry.tileentities.TileEntityLepDummy;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Horizontal arm with a post and stay, bolted to a girder end or a pole, with a hanging insulator. */
@SideOnly(Side.CLIENT)
public class RenderCatenaryArm extends TileEntitySpecialRenderer {
    private static final ResourceLocation STEEL =
        new ResourceLocation(SovietIndustryMod.MODID, "textures/models/lep_steel.png");
    private static final double[] PORCELAIN = { 32.0D, 0.0D, 48.0D, 16.0D };
    private static final double ARM_Y = 0.65D;
    /** Half width of the pole near its top. */
    private static final double POLE_HALF = RenderCatenaryPole.HALF;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityCatenaryArm arm = (TileEntityCatenaryArm) te;
        World w = arm.getWorldObj();
        // the block the arm is bolted to
        int dx = (int) Math.round(Math.cos(Math.toRadians(arm.angle)));
        int dz = (int) Math.round(Math.sin(Math.toRadians(arm.angle)));
        int hx = arm.xCoord + dx, hz = arm.zCoord + dz;
        Block host = w.getBlock(hx, arm.yCoord, hz);

        double root = 0.5D;
        boolean onPole = isPole(w, hx, arm.yCoord, hz);
        if (onPole) {
            root = 1.0D - POLE_HALF;
        } else if (host instanceof BlockCatenaryTruss) {
            boolean alongZ = (w.getBlockMetadata(hx, arm.yCoord, hz) & 1) != 0;
            // on the long side of the girder the face is set back from the block edge
            if (alongZ ? dx != 0 : dz != 0) root = 1.0D - RenderCatenaryTruss.WIDTH / 2.0D;
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y, z + 0.5D);
        GL11.glRotatef(-arm.angle, 0.0F, 1.0F, 0.0F);
        draw(root, onPole);
        GL11.glPopMatrix();

        LepWireRenderer.render(arm, x, y, z);
    }

    static boolean isPole(IBlockAccess w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == ModBlocks.catenaryPole) return true;
        if (b != ModBlocks.lep110Dummy) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityLepDummy) || !((TileEntityLepDummy) te).valid) return false;
        TileEntityLepDummy d = (TileEntityLepDummy) te;
        return w.getBlock(d.mx, d.my, d.mz) == ModBlocks.catenaryPole;
    }

    /** root: distance from the block centre to the face the arm is bolted to. */
    static void draw(double root, boolean onPole) {
        double tip = TileEntityCatenaryArm.TIP_X;
        double low = TileEntityCatenaryArm.FEEDER_Y;
        double post = root - 0.04D;
        double poleX = root + POLE_HALF;
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(STEEL);
        List<Object> key;
        key = DisplayLists.key("arm", root, onPole);
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            line(t, post, -0.04D, post, 1.6D, 0.08D);
            line(t, root, ARM_Y, tip - 0.1D, ARM_Y, 0.07D);
            line(t, post, 1.58D, tip + 0.1D, ARM_Y + 0.03D, 0.035D);
            line(t, tip, ARM_Y, tip, low, 0.03D);
            if (onPole) {
                clamp(t, poleX, 0.04D);
                clamp(t, poleX, ARM_Y);
            }
            t.draw();
            DisplayLists.end(key);
        }

        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(RenderContactMast.TEXTURE);
        key = DisplayLists.key("armInsulator");
        if (!DisplayLists.call(key)) {
            DisplayLists.begin(key);
            t.startDrawingQuads();
            for (int i = 0; i < 3; i++) {
                LepGeo.boxUV(t, tip, low + 0.08D + i * 0.1D, 0, 0.09D, 0.03D, 0.09D, PORCELAIN, 512.0D);
            }
            t.draw();
            DisplayLists.end(key);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** A steel band around the square pole. */
    private static void clamp(Tessellator t, double x, double y) {
        double h = POLE_HALF + 0.025D;
        LepGeo.boxUV(t, x, y, h, h + 0.02D, 0.04D, 0.02D, UV, 16.0D);
        LepGeo.boxUV(t, x, y, -h, h + 0.02D, 0.04D, 0.02D, UV, 16.0D);
        LepGeo.boxUV(t, x - h, y, 0, 0.02D, 0.04D, h, UV, 16.0D);
        LepGeo.boxUV(t, x + h, y, 0, 0.02D, 0.04D, h, UV, 16.0D);
    }

    private static final double[] UV = { 0.0D, 0.0D, 16.0D, 16.0D };

    /** Square bar in the XY plane. */
    private static void line(Tessellator t, double x1, double y1, double x2, double y2, double th) {
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        double h = th / 2.0D, nx = -dy / len * h, ny = dx / len * h;
        double[][] c = { { nx, ny, h }, { -nx, -ny, h }, { -nx, -ny, -h }, { nx, ny, -h } };
        double v = Math.min(1.0D, len);
        for (int k = 0; k < 4; k++) {
            double[] a = c[k], b = c[(k + 1) & 3];
            double mx = a[0] + b[0], my = a[1] + b[1], mz = a[2] + b[2];
            double ml = Math.sqrt(mx * mx + my * my + mz * mz);
            t.setNormal((float) (mx / ml), (float) (my / ml), (float) (mz / ml));
            t.addVertexWithUV(x1 + a[0], y1 + a[1], a[2], 0, 0);
            t.addVertexWithUV(x1 + b[0], y1 + b[1], b[2], th, 0);
            t.addVertexWithUV(x2 + b[0], y2 + b[1], b[2], th, v);
            t.addVertexWithUV(x2 + a[0], y2 + a[1], a[2], 0, v);
        }
        for (int end = 0; end < 2; end++) {
            double x = end == 0 ? x1 : x2, y = end == 0 ? y1 : y2, s = end == 0 ? -1.0D : 1.0D;
            t.setNormal((float) (s * dx / len), (float) (s * dy / len), 0.0F);
            for (int k = 0; k < 4; k++) {
                t.addVertexWithUV(x + c[k][0], y + c[k][1], c[k][2], k == 0 || k == 3 ? th : 0, k < 2 ? th : 0);
            }
        }
    }
}
