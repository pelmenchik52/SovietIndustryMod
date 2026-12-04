package com.sovietindustry.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.items.ItemCraneRemote;
import com.sovietindustry.tileentities.TileEntityCraneController;
import com.sovietindustry.tileentities.TileEntityPortCrane;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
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
        drawAimGhost(mc, pt, cx, cy, cz);

        // справжні напівпрозорі блоки (клешня, ковш, колоди)
        for (int i = 0; i < tiles.size(); i++) {
            Src te = Src.of(tiles.get(i));
            if (te == null) continue;
            double dx = te.ghostX + 0.5D - cx, dy = te.ghostY + 0.5D - cy, dz = te.ghostZ + 0.5D - cz;
            if (dx * dx + dy * dy + dz * dz > MAX_DIST_SQ) continue;
            if (te.attachment == 1) {
                drawBucketGhost(te, cx, cy, cz);
            } else if (te.attachment == 2 && !te.bucketBlocks.isEmpty()) {
                drawLogGhost(te, cx, cy, cz);
            } else if (te.attachment == 2 && te.grabbedPlayerName.isEmpty()) {
                if (te.block != null) drawBlockGhost(te.block, te.carryMeta, te.ghostX, te.ghostY, te.ghostZ, cx, cy, cz);
            }
        }

        boolean first = false;
        for (int i = 0; i < tiles.size(); i++) {
            Src te = Src.of(tiles.get(i));
            if (te == null) continue;
            if (!te.bucketBlocks.isEmpty()) continue; // кластер малюється блоками
            double dx = te.ghostX + 0.5D - cx, dy = te.ghostY + 0.5D - cy, dz = te.ghostZ + 0.5D - cz;
            if (dx * dx + dy * dy + dz * dz > MAX_DIST_SQ) continue;

            if (!first) {
                first = true;
                beginState(cx, cy, cz);
            }
            drawGhost(te.ghostX, te.ghostY, te.ghostZ);
        }
        if (first) endState();
    }

    /** Спільний вигляд на всі крани (портовий, козловий, баштовий): поля в них називаються однаково. */
    private static final class Src {
        int attachment, ghostX, ghostY, ghostZ, carryMeta;
        String grabbedPlayerName;
        List<TileEntityPortCrane.ClusterEntry> bucketBlocks;
        Block block;

        static Src of(Object o) {
            Src s = new Src();
            if (o instanceof TileEntityPortCrane) {
                TileEntityPortCrane c = (TileEntityPortCrane) o;
                if (!c.assembled || !c.carrying || !c.ghostValid) return null;
                s.attachment = c.attachment;
                s.ghostX = c.ghostX;
                s.ghostY = c.ghostY;
                s.ghostZ = c.ghostZ;
                s.carryMeta = c.carryMeta;
                s.grabbedPlayerName = c.grabbedPlayerName;
                s.bucketBlocks = c.bucketBlocks;
                s.block = c.getCarriedBlock();
                return s;
            }
            if (o instanceof TileEntityCraneController) {
                TileEntityCraneController c = (TileEntityCraneController) o;
                if (!c.assembled || !c.carrying || !c.ghostValid) return null;
                s.attachment = c.attachment;
                s.ghostX = c.ghostX;
                s.ghostY = c.ghostY;
                s.ghostZ = c.ghostZ;
                s.carryMeta = c.carryMeta;
                s.grabbedPlayerName = c.grabbedPlayerName;
                s.bucketBlocks = c.bucketBlocks;
                s.block = c.getCarriedBlock();
                return s;
            }
            if (o instanceof TileEntityTowerCrane) {
                TileEntityTowerCrane c = (TileEntityTowerCrane) o;
                if (!c.carrying || !c.ghostValid) return null;
                s.attachment = c.attachment;
                s.ghostX = c.ghostX;
                s.ghostY = c.ghostY;
                s.ghostZ = c.ghostZ;
                s.carryMeta = c.carryMeta;
                s.grabbedPlayerName = c.grabbedPlayerName;
                s.bucketBlocks = c.bucketBlocks;
                s.block = c.getCarriedBlock();
                return s;
            }
            return null;
        }
    }

    private static boolean freeCell(net.minecraft.world.World w, java.util.Set<Long> used, int x, int y, int z) {
        if (y < 0 || y >= 256 || !w.blockExists(x, y, z)) return false;
        if (used.contains(key(x, y, z))) return false;
        Block c = w.getBlock(x, y, z);
        return c.isAir(w, x, y, z) || c.getMaterial().isReplaceable();
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | ((long) y & 0xFFFL);
    }

    /** Лінія колод: усі блоки лягають на один рівень, як у releaseLogLine. */
    private static void drawLogGhost(Src te, double cx, double cy, double cz) {
        net.minecraft.world.World w = Minecraft.getMinecraft().theWorld;
        if (w == null || te.bucketBlocks.isEmpty()) return;
        java.util.Set<Long> none = new java.util.HashSet<Long>();
        int y = Math.max(1, te.ghostY);
        if (!logLineFree(w, te, none, y)) return;
        while (y > 1 && logLineFree(w, te, none, y - 1)) y--;
        for (TileEntityPortCrane.ClusterEntry e : te.bucketBlocks) {
            Block b = e.getBlock();
            if (b == null) continue;
            drawBlockGhost(b, e.meta, te.ghostX + e.dx, y, te.ghostZ + e.dz, cx, cy, cz);
        }
    }

    private static boolean logLineFree(net.minecraft.world.World w, Src te, java.util.Set<Long> used, int y) {
        for (TileEntityPortCrane.ClusterEntry e : te.bucketBlocks) {
            if (!freeCell(w, used, te.ghostX + e.dx, y, te.ghostZ + e.dz)) return false;
        }
        return true;
    }

    /** Показує кожен блок кластера ковша там, де він реально ляже (та сама логіка, що в releaseBucketCluster). */
    private static void drawBucketGhost(Src te, double cx, double cy, double cz) {
        net.minecraft.world.World w = Minecraft.getMinecraft().theWorld;
        if (w == null || te.bucketBlocks.isEmpty()) return;
        java.util.List<TileEntityPortCrane.ClusterEntry> list = new java.util.ArrayList<TileEntityPortCrane.ClusterEntry>(te.bucketBlocks);
        java.util.Collections.sort(list, new java.util.Comparator<TileEntityPortCrane.ClusterEntry>() {
            @Override
            public int compare(TileEntityPortCrane.ClusterEntry a, TileEntityPortCrane.ClusterEntry b) {
                return Integer.compare(a.dy, b.dy);
            }
        });
        java.util.Set<Long> used = new java.util.HashSet<Long>();
        for (TileEntityPortCrane.ClusterEntry e : list) {
            Block b = e.getBlock();
            if (b == null) continue;
            int tx = te.ghostX + e.dx;
            int tz = te.ghostZ + e.dz;
            int ty = Math.max(1, te.ghostY + e.dy + 1);
            if (!freeCell(w, used, tx, ty, tz)) continue;
            while (ty > 0 && freeCell(w, used, tx, ty - 1, tz)) ty--;
            used.add(key(tx, ty, tz));
            drawBlockGhost(b, e.meta, tx, ty, tz, cx, cy, cz);
        }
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

    private static final float[] BLUE_FILL = { 0.20F, 0.45F, 1.0F }, BLUE_EDGE = { 0.45F, 0.70F, 1.0F };
    private static final float[] GRAY_FILL = { 0.55F, 0.55F, 0.55F }, GRAY_EDGE = { 0.85F, 0.85F, 0.85F };

    /**
     * Сірий «привид» блока, над яким зараз висить гак крана, яким керує гравець: найвищий твердий блок у
     * колонці під гаком, щоб було видно, куди націлений кран. Працює для баштового й портового (коли гравець
     * сидить у кабіні) та для козлового (коли в руці пульт, прив'язаний до нього).
     */
    @SuppressWarnings("rawtypes")
    private static void drawAimGhost(Minecraft mc, double pt, double cx, double cy, double cz) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        double[] aim = null;
        Object ride = mc.thePlayer.ridingEntity;
        if (ride instanceof EntityTowerCraneSeat) {
            TileEntityTowerCrane c = ((EntityTowerCraneSeat) ride).getCrane();
            if (c != null) aim = c.aimPoint((float) pt);
        } else if (ride instanceof EntityPortCraneSeat) {
            EntityPortCraneSeat seat = (EntityPortCraneSeat) ride;
            TileEntity te = mc.theWorld.getTileEntity(seat.cx(), seat.cy(), seat.cz());
            if (te instanceof TileEntityPortCrane && ((TileEntityPortCrane) te).assembled) {
                aim = ((TileEntityPortCrane) te).aimPoint((float) pt);
            }
        } else {
            ItemStack held = mc.thePlayer.getHeldItem();
            if (held != null && held.getItem() instanceof ItemCraneRemote && ItemCraneRemote.isBound(held)) {
                NBTTagCompound tag = held.getTagCompound();
                if (tag.getInteger("cdim") == mc.theWorld.provider.dimensionId) {
                    int x = tag.getInteger("cx"), y = tag.getInteger("cy"), z = tag.getInteger("cz");
                    if (mc.theWorld.blockExists(x, y, z)) {
                        TileEntity te = mc.theWorld.getTileEntity(x, y, z);
                        if (te instanceof TileEntityCraneController && ((TileEntityCraneController) te).assembled) {
                            aim = ((TileEntityCraneController) te).aimPoint((float) pt);
                        }
                    }
                }
            }
        }
        if (aim == null) return;

        int bx = (int) Math.floor(aim[0]);
        int bz = (int) Math.floor(aim[2]);
        int y = Math.min(255, (int) Math.floor(aim[1] - 0.001D));
        net.minecraft.world.World w = mc.theWorld;
        int by = -1;
        for (; y >= 0; y--) {
            if (!w.blockExists(bx, y, bz)) return;
            Block b = w.getBlock(bx, y, bz);
            if (!b.isAir(w, bx, y, bz) && !b.getMaterial().isReplaceable()) {
                by = y;
                break;
            }
        }
        if (by < 0) return;
        beginState(cx, cy, cz);
        drawGhost(bx, by, bz, GRAY_FILL, GRAY_EDGE);
        endState();
    }

    private static void drawGhost(int bx, int by, int bz) {
        drawGhost(bx, by, bz, BLUE_FILL, BLUE_EDGE);
    }

    private static void drawGhost(int bx, int by, int bz, float[] fillC, float[] edgeC) {
        // легка пульсація, щоб «привид» не зливався з блоками навколо
        double pulse = 0.5D + 0.5D * Math.sin(System.currentTimeMillis() * 0.005D);
        float fillA = (float) (0.28D + 0.12D * pulse);

        double x1 = bx - PAD, x2 = bx + 1 + PAD;
        double y1 = by - PAD, y2 = by + 1 + PAD;
        double z1 = bz - PAD, z2 = bz + 1 + PAD;

        // 1) слабка заливка без тесту глибини — «привид» видно навіть крізь скло, каркас крана чи землю
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        fill(x1, y1, z1, x2, y2, z2, 0.12F, fillC);
        // 2) звичайна заливка з тестом глибини — виглядає як об'єкт у світі
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        fill(x1, y1, z1, x2, y2, z2, fillA, fillC);
        // 3) яскравий контур ребер, завжди поверх усього
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glLineWidth(2.0F);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(edgeC[0], edgeC[1], edgeC[2], 0.95F);
        edge(t, x1, y1, z1, x2, y1, z1); edge(t, x2, y1, z1, x2, y1, z2);
        edge(t, x2, y1, z2, x1, y1, z2); edge(t, x1, y1, z2, x1, y1, z1);
        edge(t, x1, y2, z1, x2, y2, z1); edge(t, x2, y2, z1, x2, y2, z2);
        edge(t, x2, y2, z2, x1, y2, z2); edge(t, x1, y2, z2, x1, y2, z1);
        edge(t, x1, y1, z1, x1, y2, z1); edge(t, x2, y1, z1, x2, y2, z1);
        edge(t, x2, y1, z2, x2, y2, z2); edge(t, x1, y1, z2, x1, y2, z2);
        t.draw();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private static void fill(double x1, double y1, double z1, double x2, double y2, double z2, float a, float[] col) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(col[0], col[1], col[2], a);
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
