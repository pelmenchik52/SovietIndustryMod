package com.sovietindustry.client;

import java.util.List;

import org.lwjgl.input.Keyboard;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.entity.EntityGantryCabSeat;
import com.sovietindustry.items.ItemCraneRemote;
import com.sovietindustry.network.PacketPortCraneControl;
import com.sovietindustry.network.PacketPortCraneInteract;
import com.sovietindustry.tileentities.TileEntityCraneKKS10;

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

/** Entering the KKS-10 cab, its controls and HUD. The packets of the port crane are shared. */
@SideOnly(Side.CLIENT)
public class GantryCabClient {
    private int lastTrolley, lastTravel, lastHoist;
    private boolean lastG;
    private int lastWant = 0;
    private int travelSign = 1;
    private int ticks = 0;

    private static EntityGantryCabSeat seatOf(EntityPlayer p) {
        return p != null && p.ridingEntity instanceof EntityGantryCabSeat ? (EntityGantryCabSeat) p.ridingEntity : null;
    }

    private static TileEntityCraneKKS10 craneOf(Minecraft mc, EntityGantryCabSeat seat) {
        if (mc.theWorld == null || seat == null) return null;
        TileEntity te = mc.theWorld.getTileEntity(seat.cx(), seat.cy(), seat.cz());
        return te instanceof TileEntityCraneKKS10 ? (TileEntityCraneKKS10) te : null;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityGantryCabSeat seat = seatOf(mc.thePlayer);
        TileEntityCraneKKS10 crane = craneOf(mc, seat);
        if (seat == null || crane == null) {
            lastTrolley = lastTravel = lastHoist = 0;
            lastG = false;
            lastWant = 0;
            return;
        }
        ticks++;

        int trolley = 0, travel = 0, hoist = 0;
        boolean g = false;
        if (mc.currentScreen == null) {
            // W sends the trolley away from the cab, S brings it back
            if (Keyboard.isKeyDown(Keyboard.KEY_W)) trolley++;
            if (Keyboard.isKeyDown(Keyboard.KEY_S)) trolley--;
            if (Keyboard.isKeyDown(Keyboard.KEY_R)) hoist++;
            if (Keyboard.isKeyDown(Keyboard.KEY_F)) hoist--;
            g = Keyboard.isKeyDown(Keyboard.KEY_G);

            int want = 0;
            if (Keyboard.isKeyDown(Keyboard.KEY_RIGHT) || Keyboard.isKeyDown(Keyboard.KEY_D)) want++;
            if (Keyboard.isKeyDown(Keyboard.KEY_LEFT) || Keyboard.isKeyDown(Keyboard.KEY_A)) want--;
            if (want != 0 && want != lastWant) {
                // "right" means right of where the operator is looking when the key goes down
                int[] dx = { 1, 0, -1, 0 };
                int[] dz = { 0, 1, 0, -1 };
                double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
                double dot = dx[crane.dir & 3] * -Math.cos(yaw) + dz[crane.dir & 3] * -Math.sin(yaw);
                travelSign = dot >= 0.0D ? 1 : -1;
            }
            lastWant = want;
            travel = want * travelSign;
        }

        int action = g && !lastG ? 1 : 0;
        lastG = g;
        boolean changed = trolley != lastTrolley || travel != lastTravel || hoist != lastHoist;
        boolean active = trolley != 0 || travel != 0 || hoist != 0;
        if (changed || action == 1 || (active && ticks % 10 == 0)) {
            lastTrolley = trolley;
            lastTravel = travel;
            lastHoist = hoist;
            SovietIndustryMod.network.sendToServer(new PacketPortCraneControl(
                seat.cx(), seat.cy(), seat.cz(), 0, trolley, travel, hoist, action));
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.button != 1 || !e.buttonstate) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.theWorld == null || mc.currentScreen != null || p.ridingEntity != null || p.isSneaking()) return;
        ItemStack held = p.getHeldItem();
        if (held != null && (held.getItem() instanceof ItemBlock || held.getItem() instanceof ItemCraneRemote)) return;

        Vec3 eye = p.getPosition(1.0F);
        Vec3 look = p.getLook(1.0F);
        double reach = Math.max(6.0D, mc.playerController.getBlockReachDistance() + 1.0D);
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);

        double best = Double.MAX_VALUE;
        TileEntityCraneKKS10 hit = null;
        List<?> tes = mc.theWorld.loadedTileEntityList;
        for (Object o : tes) {
            if (!(o instanceof TileEntityCraneKKS10)) continue;
            TileEntityCraneKKS10 c = (TileEntityCraneKKS10) o;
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
        if (mc.objectMouseOver != null && mc.objectMouseOver.hitVec != null
            && eye.distanceTo(mc.objectMouseOver.hitVec) < best - 1.5D) {
            return;
        }
        SovietIndustryMod.network.sendToServer(new PacketPortCraneInteract(hit.xCoord, hit.yCoord, hit.zCoord));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        TileEntityCraneKKS10 crane = craneOf(mc, seatOf(mc.thePlayer));
        if (crane == null) return;

        String load = StatCollector.translateToLocal("gui.crane.empty");
        Block b = crane.getCarriedBlock();
        if (!crane.grabbedPlayerName.isEmpty()) {
            load = crane.grabbedPlayerName;
        } else if (b != null) {
            load = b.getLocalizedName();
            if (crane.bucketBlocks.size() > 1) load += " (x" + crane.bucketBlocks.size() + ")";
        }

        String line1 = StatCollector.translateToLocal("gui.crane.load") + ": " + load;
        if (crane.carrying && crane.cargoOver) line1 += "  \u00a7a[" + StatCollector.translateToLocal("gui.crane.overWagon") + "]";
        String line2 = StatCollector.translateToLocal("gui.crane.trolley") + ": "
            + String.format("%.1f", crane.t) + "   "
            + StatCollector.translateToLocal("hud.portcrane.hook") + ": " + String.format("%.1f", crane.hookTipLocal(crane.h));
        String line3 = StatCollector.translateToLocal("hud.gantrycab.keys");
        mc.fontRenderer.drawStringWithShadow(line1, 6, 6, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow(line2, 6, 17, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow(line3, 6, 28, 0xA0A0A0);
    }
}
