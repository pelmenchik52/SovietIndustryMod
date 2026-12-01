package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Синій напівпрозорий «привид» блока: показує, куди ляже вантаж крана, якщо зараз відпустити гак.
 * Позиція рахується в TileEntityPortCrane.updateGhost() тією ж логікою, що й release().
 *
 * Реєстрація (один раз, тільки на клієнті, напр. у ClientProxy.init):
 *     CranePlacementGhost.register();
 */
@SideOnly(Side.CLIENT)
public final class CranePlacementGhost {

    private static final double MAX_DIST_SQ = 128.0D * 128.0D;
    private static final double PAD = 0.004D;

    /** true — раз на 2 с писати в чат стан підсвітки (для налагодження). Потім поставте false. */
    public static boolean DEBUG = false;

    private static final RenderBlocks BLOCK_RENDERER = new RenderBlocks();
    private static boolean registered = false;
    private static long lastDebug = 0L;

    private CranePlacementGhost() {
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(new CranePlacementGhost());
    }

    private static void debug(Minecraft mc, String msg) {
        long now = System.currentTimeMillis();
        if (now - lastDebug < 2000L || mc.thePlayer == null) return;
        lastDebug = now;
        mc.thePlayer.addChatMessage(new ChatComponentText("[CraneGhost] " + msg));
    }

    @SubscribeEvent
    @SuppressWarnings("rawtypes")
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.renderViewEntity == null) return;

        EntityLivingBase view = mc.renderViewEntity;
        double pt = event.partialTicks;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        List tiles = mc.theWorld.loadedTileEntityList;
        if (DEBUG) {
            int n = 0;
            String info = null;
            for (int i = 0; i < tiles.size(); i++) {
                Object o = tiles.get(i);
                if (!(o instanceof TileEntityPortCrane)) continue;
                TileEntityPortCrane c = (TileEntityPortCrane) o;
                n++;
                if (info == null || c.carrying) {
                    info = "assembled=" + c.assembled + " carrying=" + c.carrying + " cargoOver=" + c.cargoOver
                        + " ghostValid=" + c.ghostValid + " why=" + c.ghostWhy
                        + (c.ghostValid ? " cell=" + c.ghostX + "," + c.ghostY + "," + c.ghostZ : "");
                }
            }
            debug(mc, n == 0 ? "handler works, but no crane TileEntity in loadedTileEntityList" : ("cranes=" + n + " " + info));
        }
        // справжній напівпрозорий блок для клешні (пісок, ґрунт тощо)
        for (int i = 0; i < tiles.size(); i++) {
            Object o = tiles.get(i);
            if (!(o instanceof TileEntityPortCrane)) continue;
            TileEntityPortCrane te = (TileEntityPortCrane) o;
            if (!te.assembled || !te.carrying || !te.ghostValid) continue;
            if (te.attachment != TileEntityPortCrane.ATT_CLAW || !te.grabbedPlayerName.isEmpty()) continue;
            double dx = te.ghostX + 0.5D - cx, dy = te.ghostY + 0.5D - cy, dz = te.ghostZ + 0.5D - cz;
            if (dx * dx + dy * dy + dz * dz > MAX_DIST_SQ) continue;
            Block blk = te.getCarriedBlock();
            if (blk != null) drawBlockGhost(blk, te.carryMeta, te.ghostX, te.ghostY, te.ghostZ, cx, cy, cz);
        }

        TileEntityPortCrane first = null;
        for (int i = 0; i < tiles.size(); i++) {
            Object o = tiles.get(i);
            if (!(o instanceof TileEntityPortCrane)) continue;
            TileEntityPortCrane te = (TileEntityPortCrane) o;
            if (!te.assembled || !te.carrying || !te.ghostValid) continue;
            double dx = te.ghostX + 0.5D - cx, dy = te.ghostY + 0.5D - cy, dz = te.ghostZ + 0.5D - cz;
            if (dx * dx + dy * dy + dz * dz > MAX_DIST_SQ) continue;

            if (first == null) {
                first = te;
                beginState(cx, cy, cz);
            }
            drawGhost(te.ghostX, te.ghostY, te.ghostZ);
        }
        if (first != null) endState();
    }

    private static void drawBlockGhost(Block blk, int meta, int bx, int by, int bz, double cx, double cy, double cz) {
        double pulse = 0.5D + 0.5D * Math.sin(System.currentTimeMillis() * 0.005D);
        float alpha = (float) (0.45D + 0.15D * pulse);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(bx + 0.5D - cx, by + 0.5D - cy, bz + 0.5D - cz);
        GL11.glScaled(0.999D, 0.999D, 0.999D);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glColor4f(0.65F, 0.80F, 1.0F, alpha); // блакитний відтінок
        BLOCK_RENDERER.useInventoryTint = false;   // інакше renderBlockAsItem скине колір/альфу
        BLOCK_RENDERER.renderBlockAsItem(blk, meta, 1.0F);
        BLOCK_RENDERER.useInventoryTint = true;
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void beginState(double cx, double cy, double cz) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LINE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(-cx, -cy, -cz);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
    }

    private static void endState() {
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawGhost(int bx, int by, int bz) {
        // легка пульсація, щоб «привид» не зливався з блоками навколо
        double pulse = 0.5D + 0.5D * Math.sin(System.currentTimeMillis() * 0.005D);
        float fillA = (float) (0.28D + 0.12D * pulse);

        double x1 = bx - PAD, x2 = bx + 1 + PAD;
        double y1 = by - PAD, y2 = by + 1 + PAD;
        double z1 = bz - PAD, z2 = bz + 1 + PAD;

        // 1) слабка заливка без тесту глибини — «привид» видно навіть крізь скло, каркас крана чи землю
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        fill(x1, y1, z1, x2, y2, z2, 0.12F);
        // 2) звичайна заливка з тестом глибини — виглядає як об'єкт у світі
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        fill(x1, y1, z1, x2, y2, z2, fillA);
        // 3) яскравий контур ребер, завжди поверх усього
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glLineWidth(2.0F);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(0.45F, 0.70F, 1.0F, 0.95F);
        edge(t, x1, y1, z1, x2, y1, z1); edge(t, x2, y1, z1, x2, y1, z2);
        edge(t, x2, y1, z2, x1, y1, z2); edge(t, x1, y1, z2, x1, y1, z1);
        edge(t, x1, y2, z1, x2, y2, z1); edge(t, x2, y2, z1, x2, y2, z2);
        edge(t, x2, y2, z2, x1, y2, z2); edge(t, x1, y2, z2, x1, y2, z1);
        edge(t, x1, y1, z1, x1, y2, z1); edge(t, x2, y1, z1, x2, y2, z1);
        edge(t, x2, y1, z2, x2, y2, z2); edge(t, x1, y1, z2, x1, y2, z2);
        t.draw();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private static void fill(double x1, double y1, double z1, double x2, double y2, double z2, float a) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(0.20F, 0.45F, 1.0F, a);
        t.addVertex(x1, y1, z1); t.addVertex(x2, y1, z1); t.addVertex(x2, y1, z2); t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z2); t.addVertex(x2, y2, z2); t.addVertex(x2, y2, z1); t.addVertex(x1, y2, z1);
        t.addVertex(x1, y1, z1); t.addVertex(x1, y2, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z2); t.addVertex(x2, y2, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y1, z2);
        t.addVertex(x1, y1, z2); t.addVertex(x1, y2, z2); t.addVertex(x1, y2, z1); t.addVertex(x1, y1, z1);
        t.addVertex(x2, y1, z1); t.addVertex(x2, y2, z1); t.addVertex(x2, y2, z2); t.addVertex(x2, y1, z2);
        t.draw();
    }

    private static void edge(Tessellator t, double ax, double ay, double az, double bx, double by, double bz) {
        t.addVertex(ax, ay, az);
        t.addVertex(bx, by, bz);
    }
}
