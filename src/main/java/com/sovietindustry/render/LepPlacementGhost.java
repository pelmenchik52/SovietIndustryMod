package com.sovietindustry.render;

import java.util.HashSet;
import java.util.Set;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.blocks.PlacementPreview;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

/** Blue or red phantom of a pylon, substation or portal held in hand. */
@SideOnly(Side.CLIENT)
public class LepPlacementGhost {
    private static final int REFRESH_TICKS = 5;
    private static final int[][] FACES = { { -1, 0, 0 }, { 1, 0, 0 }, { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 } };
    private static final int[][][] CORNERS = {
        { { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 }, { 0, 1, 0 } },
        { { 1, 0, 0 }, { 1, 1, 0 }, { 1, 1, 1 }, { 1, 0, 1 } },
        { { 0, 0, 0 }, { 1, 0, 0 }, { 1, 0, 1 }, { 0, 0, 1 } },
        { { 0, 1, 0 }, { 0, 1, 1 }, { 1, 1, 1 }, { 1, 1, 0 } },
        { { 0, 0, 0 }, { 0, 1, 0 }, { 1, 1, 0 }, { 1, 0, 0 } },
        { { 0, 0, 1 }, { 1, 0, 1 }, { 1, 1, 1 }, { 0, 1, 1 } }
    };

    private PlacementPreview preview;
    private final Set<String> occupied = new HashSet<String>();
    private String lastKey;
    private long lastTime;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || mc.renderViewEntity == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        MovingObjectPosition hit = mc.objectMouseOver;
        if (held == null || hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        Block block = Block.getBlockFromItem(held.getItem());
        if (block == null || block == Blocks.air) return;

        World w = mc.theWorld;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ, side = hit.sideHit;
        Block clicked = w.getBlock(x, y, z);
        boolean intoClicked = clicked == Blocks.vine || clicked == Blocks.tallgrass || clicked == Blocks.deadbush
            || clicked.isReplaceable(w, x, y, z)
            || clicked == Blocks.snow_layer && (w.getBlockMetadata(x, y, z) & 7) < 1;
        if (!intoClicked) {
            if (side == 0) y--;
            if (side == 1) y++;
            if (side == 2) z--;
            if (side == 3) z++;
            if (side == 4) x--;
            if (side == 5) x++;
        }

        String key = block.getUnlocalizedName() + ':' + x + ':' + y + ':' + z + ':' + Math.round(mc.thePlayer.rotationYaw / 5.0F);
        long time = w.getTotalWorldTime();
        if (!key.equals(lastKey) || time - lastTime >= REFRESH_TICKS) {
            lastKey = key;
            lastTime = time;
            preview = PlacementPreview.of(block, w, x, y, z, mc.thePlayer.rotationYaw);
            occupied.clear();
            if (preview != null) {
                for (int[] c : preview.cells) occupied.add(c[0] + ":" + c[1] + ":" + c[2]);
            }
        }
        if (preview == null) return;
        draw(mc.renderViewEntity, event.partialTicks);
    }

    private void draw(EntityLivingBase view, float pt) {
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        float r = preview.valid ? 0.20F : 1.0F;
        float g = preview.valid ? 0.50F : 0.15F;
        float b = preview.valid ? 1.0F : 0.15F;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LINE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(-cx, -cy, -cz);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(r, g, b, 0.22F);
        for (int[] c : preview.cells) {
            for (int f = 0; f < FACES.length; f++) {
                if (hidden(c, f)) continue;
                for (int[] v : CORNERS[f]) t.addVertex(c[0] + v[0], c[1] + v[1], c[2] + v[2]);
            }
        }
        t.draw();

        GL11.glLineWidth(1.0F);
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(r, g, b, 0.60F);
        for (int[] c : preview.cells) {
            for (int f = 0; f < FACES.length; f++) {
                if (hidden(c, f)) continue;
                for (int i = 0; i < 4; i++) {
                    int[] a = CORNERS[f][i], n = CORNERS[f][(i + 1) % 4];
                    t.addVertex(c[0] + a[0], c[1] + a[1], c[2] + a[2]);
                    t.addVertex(c[0] + n[0], c[1] + n[1], c[2] + n[2]);
                }
            }
        }
        t.draw();

        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private boolean hidden(int[] c, int face) {
        int[] d = FACES[face];
        return occupied.contains((c[0] + d[0]) + ":" + (c[1] + d[1]) + ":" + (c[2] + d[2]));
    }
}
