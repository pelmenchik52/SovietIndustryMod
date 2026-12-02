package com.sovietindustry.render;

import com.sovietindustry.SovietIndustryMod;
import com.sovietindustry.entity.EntityTowerCraneSeat;
import com.sovietindustry.network.PacketTowerCraneCmd;
import com.sovietindustry.tileentities.TileEntityTowerCrane;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/**
 * Клієнтська частина: рендерери, зчитування клавіш у кабіні й поворот камери разом із краном.
 * A/D — поворот, W/S — візок, Пробіл — гак вгору, Ctrl — гак вниз, Shift — вийти.
 */
@SideOnly(Side.CLIENT)
public class TowerCraneClient {

    private int lastSlew, lastTrol, lastRope, keepAlive;

    public static void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityTowerCrane.class, new TileEntityTowerCraneRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EntityTowerCraneSeat.class, new SeatRender());
        FMLCommonHandler.instance().bus().register(new TowerCraneClient());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;

        if (p == null || !(p.ridingEntity instanceof EntityTowerCraneSeat)) {
            if (lastSlew != 0 || lastTrol != 0 || lastRope != 0) {
                SovietIndustryMod.network.sendToServer(new PacketTowerCraneCmd(0, 0, 0));
                lastSlew = lastTrol = lastRope = 0;
            }
            return;
        }

        EntityTowerCraneSeat seat = (EntityTowerCraneSeat) p.ridingEntity;
        TileEntityTowerCrane te = seat.getCrane();

        // камера обертається разом із кабіною
        if (te != null) {
            float d = (float) (te.phi - te.prevPhi);
            if (Math.abs(d) < 5.0F) {
                p.rotationYaw += d;
                p.prevRotationYaw += d;
            }
        }

        int slew = 0, trol = 0, rope = 0;
        if (mc.currentScreen == null) {
            slew = (mc.gameSettings.keyBindRight.getIsKeyPressed() ? 1 : 0)
                 - (mc.gameSettings.keyBindLeft.getIsKeyPressed() ? 1 : 0);
            trol = (mc.gameSettings.keyBindForward.getIsKeyPressed() ? 1 : 0)
                 - (mc.gameSettings.keyBindBack.getIsKeyPressed() ? 1 : 0);
            rope = (mc.gameSettings.keyBindJump.getIsKeyPressed() ? 1 : 0)
                 - (mc.gameSettings.keyBindSprint.getIsKeyPressed() ? 1 : 0);
        }

        boolean changed = slew != lastSlew || trol != lastTrol || rope != lastRope;
        boolean active = slew != 0 || trol != 0 || rope != 0;
        if (changed || (active && ++keepAlive >= 4)) {
            keepAlive = 0;
            SovietIndustryMod.network.sendToServer(new PacketTowerCraneCmd(slew, trol, rope));
            lastSlew = slew;
            lastTrol = trol;
            lastRope = rope;
        }
    }

    /** Сидіння невидиме. */
    public static class SeatRender extends Render {
        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {}

        @Override
        protected ResourceLocation getEntityTexture(Entity entity) {
            return null;
        }
    }
}
