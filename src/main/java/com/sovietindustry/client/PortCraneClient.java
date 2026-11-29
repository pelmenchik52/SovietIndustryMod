package com.sovietindustry.client;

import java.util.List;

import org.lwjgl.input.Keyboard;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.crane.PortCraneKin;
import com.sovietindustry.entity.EntityPortCraneSeat;
import com.sovietindustry.network.PacketPortCraneControl;
import com.sovietindustry.network.PacketPortCraneInteract;
import com.sovietindustry.tileentities.TileEntityPortCrane;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

/**
 * Клієнтська частина портового крана:
 *  - ПКМ по крану (ноги, платформа) порожньою рукою або з фарбою: пакет на сервер (сісти / перефарбувати);
 *  - у кабіні: клавіші W/S стріла, A/D поворот, стрілки вліво/вправо кран уздовж колії, R/F гак, G захоплення;
 *  - підказка на екрані.
 */
@SideOnly(Side.CLIENT)
public class PortCraneClient {

    private int lastSlew, lastLuff, lastTravel, lastHoist;
    private boolean lastG;
    private int lastWant = 0;
    private int travelSign = 1;
    private int ticks = 0;

    private static EntityPortCraneSeat seatOf(EntityPlayer p) {
        return p != null && p.ridingEntity instanceof EntityPortCraneSeat ? (EntityPortCraneSeat) p.ridingEntity : null;
    }

    private static TileEntityPortCrane craneOf(Minecraft mc, EntityPortCraneSeat seat) {
        if (mc.theWorld == null || seat == null) return null;
        TileEntity te = mc.theWorld.getTileEntity(seat.cx(), seat.cy(), seat.cz());
        return te instanceof TileEntityPortCrane ? (TileEntityPortCrane) te : null;
    }

    // ------------------------------------------------------------ клавіші

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPortCraneSeat seat = seatOf(mc.thePlayer);
        TileEntityPortCrane crane = craneOf(mc, seat);
        if (seat == null || crane == null) {
            lastSlew = lastLuff = lastTravel = lastHoist = 0;
            lastG = false;
            lastWant = 0;
            return;
        }
        ticks++;

        int slew = 0, luff = 0, travel = 0, hoist = 0;
        boolean g = false;
        if (mc.currentScreen == null) {
            if (Keyboard.isKeyDown(Keyboard.KEY_D)) slew++;
            if (Keyboard.isKeyDown(Keyboard.KEY_A)) slew--;
            if (Keyboard.isKeyDown(Keyboard.KEY_W)) luff++;
            if (Keyboard.isKeyDown(Keyboard.KEY_S)) luff--;
            if (Keyboard.isKeyDown(Keyboard.KEY_R)) hoist++;
            if (Keyboard.isKeyDown(Keyboard.KEY_F)) hoist--;
            g = Keyboard.isKeyDown(Keyboard.KEY_G);

            int want = 0;
            if (Keyboard.isKeyDown(Keyboard.KEY_RIGHT)) want++;
            if (Keyboard.isKeyDown(Keyboard.KEY_LEFT)) want--;
            if (want != 0 && want != lastWant) {
                // «Вправо» це вправо відносно погляду гравця; напрям вибираємо в момент натискання
                int[] dx = { 1, 0, -1, 0 };
                int[] dz = { 0, 1, 0, -1 };
                double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
                double rx = -Math.cos(yaw);
                double rz = -Math.sin(yaw);
                double dot = dx[crane.dir & 3] * rx + dz[crane.dir & 3] * rz;
                travelSign = dot >= 0.0D ? 1 : -1;
            }
            lastWant = want;
            travel = want * travelSign;
        }

        int action = g && !lastG ? 1 : 0;
        lastG = g;
        boolean changed = slew != lastSlew || luff != lastLuff || travel != lastTravel || hoist != lastHoist;
        boolean active = slew != 0 || luff != 0 || travel != 0 || hoist != 0;
        if (changed || action == 1 || (active && ticks % 10 == 0)) {
            lastSlew = slew;
            lastLuff = luff;
            lastTravel = travel;
            lastHoist = hoist;
            SovietIndustryMod.network.sendToServer(new PacketPortCraneControl(
                seat.cx(), seat.cy(), seat.cz(), slew, luff, travel, hoist, action));
        }
    }

    // ------------------------------------------------------------ ПКМ по крану

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.button != 1 || !e.buttonstate) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.theWorld == null || mc.currentScreen != null || p.ridingEntity != null || p.isSneaking()) return;
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() instanceof ItemBlock) return; // блоки ставимо як завжди

        Vec3 eye = p.getPosition(1.0F);
        Vec3 look = p.getLook(1.0F);
        double reach = Math.max(6.0D, mc.playerController.getBlockReachDistance() + 1.0D);
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);

        double best = Double.MAX_VALUE;
        TileEntityPortCrane hit = null;
        List<?> tes = mc.theWorld.loadedTileEntityList;
        for (Object o : tes) {
            if (!(o instanceof TileEntityPortCrane)) continue;
            TileEntityPortCrane c = (TileEntityPortCrane) o;
            if (!c.assembled) continue;
            for (AxisAlignedBB b : c.pickBoxes()) {
                MovingObjectPosition mop = b.calculateIntercept(eye, end);
                if (mop == null || mop.hitVec == null) continue;
                double d = eye.distanceTo(mop.hitVec);
                if (d < best) {
                    best = d;
                    hit = c;
                }
            }
        }
        if (hit == null) return;
        // Якщо набагато ближче інший блок чи сутність (двері, кнопка), клац їм. Блок землі біля ноги не заважає.
        if (mc.objectMouseOver != null && mc.objectMouseOver.hitVec != null
            && eye.distanceTo(mc.objectMouseOver.hitVec) < best - 1.5D) {
            return;
        }
        SovietIndustryMod.network.sendToServer(new PacketPortCraneInteract(hit.xCoord, hit.yCoord, hit.zCoord));
        e.setCanceled(true);
    }

    // ------------------------------------------------------------ підказка

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPortCraneSeat seat = seatOf(mc.thePlayer);
        TileEntityPortCrane crane = craneOf(mc, seat);
        if (crane == null) return;

        String load = StatCollector.translateToLocal("gui.crane.empty");
        Block b = crane.getCarriedBlock();
        if (b != null) load = b.getLocalizedName();
        String line1 = StatCollector.translateToLocal("gui.crane.load") + ": " + load;
        if (crane.carrying && crane.cargoOver) line1 += "  \u00a7a[" + StatCollector.translateToLocal("gui.crane.overWagon") + "]";
        String line2 = StatCollector.translateToLocal("hud.portcrane.reach") + ": "
            + String.format("%.1f", PortCraneKin.reach(crane.theta)) + "   "
            + StatCollector.translateToLocal("hud.portcrane.hook") + ": " + String.format("%.1f", crane.hy);
        String line3 = StatCollector.translateToLocal("hud.portcrane.keys");
        mc.fontRenderer.drawStringWithShadow(line1, 6, 6, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow(line2, 6, 17, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow(line3, 6, 28, 0xA0A0A0);
    }
}
